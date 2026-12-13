import fs from "node:fs/promises";
import path from "node:path";
import { deflateRawSync } from "node:zlib";
import sharp from "sharp";

const root = process.cwd();
const example = path.join(root, "public/examples/wecom/wecom-demo");
const output = path.join(root, "outputs/wecom-authoring");
await fs.mkdir(output, { recursive: true });
await fs.mkdir(path.join(example, "samples"), { recursive: true });
await fs.mkdir(path.join(root, "src/content/posts/wecom/images"), {
	recursive: true,
});

const crcTable = Array.from({ length: 256 }, (_, index) => {
	let value = index;
	for (let bit = 0; bit < 8; bit++)
		value = value & 1 ? 0xedb88320 ^ (value >>> 1) : value >>> 1;
	return value >>> 0;
});
function crc32(buffer) {
	let crc = 0xffffffff;
	for (const byte of buffer) crc = crcTable[(crc ^ byte) & 255] ^ (crc >>> 8);
	return (crc ^ 0xffffffff) >>> 0;
}
function zip(entries) {
	const local = [];
	const central = [];
	let offset = 0;
	for (const [filename, input] of entries) {
		const name = Buffer.from(filename, "utf8");
		const data = Buffer.isBuffer(input) ? input : Buffer.from(input, "utf8");
		const compressed = deflateRawSync(data);
		const header = Buffer.alloc(30);
		header.writeUInt32LE(0x04034b50, 0);
		header.writeUInt16LE(20, 4);
		header.writeUInt16LE(0x800, 6);
		header.writeUInt16LE(8, 8);
		header.writeUInt16LE(0x5d8d, 12); // 2026-12-13
		header.writeUInt32LE(crc32(data), 14);
		header.writeUInt32LE(compressed.length, 18);
		header.writeUInt32LE(data.length, 22);
		header.writeUInt16LE(name.length, 26);
		local.push(header, name, compressed);
		const directory = Buffer.alloc(46);
		directory.writeUInt32LE(0x02014b50, 0);
		directory.writeUInt16LE(20, 4);
		header.copy(directory, 6, 4, 30);
		directory.writeUInt32LE(offset, 42);
		central.push(directory, name);
		offset += header.length + name.length + compressed.length;
	}
	const directory = Buffer.concat(central);
	const end = Buffer.alloc(22);
	end.writeUInt32LE(0x06054b50, 0);
	end.writeUInt16LE(entries.length, 8);
	end.writeUInt16LE(entries.length, 10);
	end.writeUInt32LE(directory.length, 12);
	end.writeUInt32LE(offset, 16);
	return Buffer.concat([...local, directory, end]);
}

const xml = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>';
const workbook = zip([
	[
		"[Content_Types].xml",
		`${xml}<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/></Types>`,
	],
	[
		"_rels/.rels",
		`${xml}<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>`,
	],
	[
		"xl/workbook.xml",
		`${xml}<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="日报" sheetId="1" r:id="rId1"/></sheets></workbook>`,
	],
	[
		"xl/_rels/workbook.xml.rels",
		`${xml}<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/></Relationships>`,
	],
	[
		"xl/worksheets/sheet1.xml",
		`${xml}<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData><row r="1"><c r="A1" t="inlineStr"><is><t>项目</t></is></c><c r="B1" t="inlineStr"><is><t>完成数量</t></is></c></row><row r="2"><c r="A2" t="inlineStr"><is><t>订单核对</t></is></c><c r="B2"><v>42</v></c></row><row r="3"><c r="A3" t="inlineStr"><is><t>报表整理</t></is></c><c r="B3"><v>18</v></c></row></sheetData></worksheet>`,
	],
]);
await fs.writeFile(path.join(example, "samples/report.xlsx"), workbook);

const stream =
	"BT /F1 20 Tf 72 750 Td (Daily Report) Tj 0 -36 Td /F1 12 Tf (Orders checked: 42) Tj 0 -24 Td (Reports prepared: 18) Tj ET\n";
const objects = [
	"<< /Type /Catalog /Pages 2 0 R >>",
	"<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
	"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>",
	"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>",
	`<< /Length ${Buffer.byteLength(stream)} >>\nstream\n${stream}endstream`,
];
let pdf = "%PDF-1.4\n";
const offsets = [0];
for (const [index, object] of objects.entries()) {
	offsets.push(Buffer.byteLength(pdf));
	pdf += `${index + 1} 0 obj\n${object}\nendobj\n`;
}
const xref = Buffer.byteLength(pdf);
pdf += `xref\n0 6\n0000000000 65535 f \n${offsets
	.slice(1)
	.map((n) => `${String(n).padStart(10, "0")} 00000 n \n`)
	.join("")}trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n${xref}\n%%EOF\n`;
await fs.writeFile(path.join(example, "samples/report.pdf"), pdf);
const chart = Buffer.from(
	'<svg xmlns="http://www.w3.org/2000/svg" width="640" height="360"><rect width="640" height="360" fill="#f4f7fa"/><path d="M80 50V300H590" fill="none" stroke="#667085" stroke-width="3"/><rect x="150" y="132" width="100" height="168" fill="#497d9d"/><rect x="350" y="228" width="100" height="72" fill="#75aa9d"/><text x="180" y="110" font-size="28" fill="#344054">42</text><text x="380" y="205" font-size="28" fill="#344054">18</text></svg>',
);
await sharp(chart).png().toFile(path.join(example, "samples/chart.png"));

// Optional source directory for the initial import; later runs use workspace originals.
const generated = process.argv[2];
const covers = [
	["application", "exec-43f629af-8983-488d-a48c-40e7daf0e08c.png"],
	["message-push", "exec-ea0b253d-ddba-43a5-b598-08463d03ea2c.png"],
];
const supplement = JSON.parse(
	await fs.readFile(
		path.join(root, "docs/wecom-authoring/supplement-cover-files.json"),
		"utf8",
	),
);
covers.push(...supplement.covers.map((cover) => [cover.slug, cover.source]));
for (const [name, filename] of covers) {
	const original = path.join(output, `${name}-original.png`);
	if (generated) await fs.copyFile(path.join(generated, filename), original);
	try {
		await fs.access(original);
	} catch {
		await fs.access(
			path.join(root, `src/content/posts/wecom/images/${name}-cover.webp`),
		);
		continue;
	}
	const image = sharp(original);
	const metadata = await image.metadata();
	if (metadata.width * 2 !== metadata.height * 3)
		throw new Error(`${name}: cover must be 3:2`);
	await image
		.webp({ quality: 90 })
		.toFile(
			path.join(root, `src/content/posts/wecom/images/${name}-cover.webp`),
		);
	await sharp(original)
		.resize(300)
		.png()
		.toFile(path.join(output, `${name}-thumb.png`));
	await sharp(original)
		.extract(
			supplement.covers.find((cover) => cover.slug === name)?.crop ?? {
				left: 240,
				top: 230,
				width: 900,
				height: 730,
			},
		)
		.png()
		.toFile(path.join(output, `${name}-hands.png`));
}

for (const [name] of covers) {
	const file = path.join(root, `src/content/posts/wecom/${name}.md`);
	try {
		let article = await fs.readFile(file, "utf8");
		for (const match of [
			...article.matchAll(
				/<!-- example:start ([\w./-]+) -->[\s\S]*?<!-- example:end -->/g,
			),
		]) {
			const filename = match[1];
			const source = await fs.readFile(path.join(example, filename), "utf8");
			const extension = path.extname(filename);
			const language =
				{
					".java": "java",
					".xml": "xml",
					".html": "html",
					".js": "javascript",
					".yml": "yaml",
					".conf": "nginx",
					".service": "ini",
					".example": "ini",
				}[extension] ?? "text";
			article = article.replace(
				match[0],
				`<!-- example:start ${filename} -->\n\n\`\`\`${language} title="${filename.split("/").at(-1)}"\n${source.trimEnd()}\n\`\`\`\n\n<!-- example:end -->`,
			);
		}
		await fs.writeFile(file, article);
	} catch (error) {
		if (error.code !== "ENOENT") throw error;
	}
}

async function collect(folder, prefix = "wecom-demo") {
	const entries = [];
	for (const entry of (await fs.readdir(folder, { withFileTypes: true })).sort(
		(a, b) => a.name.localeCompare(b.name),
	)) {
		if (
			["target", "data", ".env"].includes(entry.name) ||
			entry.name.startsWith(".env.")
		)
			continue;
		const file = path.join(folder, entry.name);
		const name = `${prefix}/${entry.name}`;
		if (entry.isDirectory()) entries.push(...(await collect(file, name)));
		else entries.push([name, await fs.readFile(file)]);
	}
	return entries;
}
const sources = await collect(example);
await fs.writeFile(
	path.join(root, "public/examples/wecom/wecom-demo.zip"),
	zip(sources),
);
console.log(
	`Prepared ${covers.length} covers, 3 sample attachments, ${sources.length} project files and downloadable ZIP.`,
);
