import assert from "node:assert/strict";
import fs from "node:fs/promises";
import { test } from "node:test";
import vm from "node:vm";

const source = await fs.readFile(
	new URL("../../main/resources/static/sdk-demo.js", import.meta.url),
	"utf8",
);
async function setup(unauthorized = false) {
	const elements = {
		"#status": { textContent: "" },
		"#result": { textContent: "" },
		"#scan": {
			disabled: true,
			addEventListener(event, action) {
				this[event] = action;
			},
		},
	};
	const calls = [];
	let registration;
	let scans = 0;
	const context = vm.createContext({
		document: { querySelector: (selector) => elements[selector] },
		fetch: async (url, options) => {
			calls.push({ url, options });
			return {
				ok: !unauthorized,
				status: unauthorized ? 401 : 200,
				json: async () =>
					url === "/api/me"
						? { userid: "reader" }
						: url === "/api/jssdk/config"
							? { corpId: "demo-corp", agentId: 1000002 }
							: { timestamp: 1, nonceStr: "nonce", signature: "signature" },
			};
		},
		ww: {
			register(value) {
				registration = value;
			},
			async scanQRCode() {
				scans++;
				return { resultStr: "report:42" };
			},
		},
	});
	await vm.runInContext(source, context);
	return {
		elements,
		calls,
		get registration() {
			return registration;
		},
		get scans() {
			return scans;
		},
	};
}

test("requests identity first and scans only after an explicit click", async () => {
	const page = await setup();
	assert.equal(page.calls[0].url, "/api/me");
	assert.equal(page.registration.corpId, "demo-corp");
	assert.equal(page.scans, 0);
	await page.elements["#scan"].click();
	assert.equal(page.scans, 1);
	assert.equal(page.elements["#result"].textContent, "report:42");
	assert.equal(page.elements["#scan"].disabled, false);
});

test("encodes the exact signing URL and strips its fragment", async () => {
	const page = await setup();
	await page.registration.getConfigSignature(
		"https://reports.example.com/sdk-demo.html?report=42#details",
	);
	const request = page.calls.at(-1);
	assert.equal(
		request.url,
		"/api/jssdk/signature?url=https%3A%2F%2Freports.example.com%2Fsdk-demo.html%3Freport%3D42",
	);
	assert.equal(request.options.credentials, "same-origin");
	assert.equal(request.options.cache, "no-store");
});

test("keeps the button disabled and does not register SDK when logged out", async () => {
	const page = await setup(true);
	assert.equal(page.registration, undefined);
	assert.equal(page.scans, 0);
	assert.equal(page.elements["#scan"].disabled, true);
	assert.match(page.elements["#status"].textContent, /401/);
});
