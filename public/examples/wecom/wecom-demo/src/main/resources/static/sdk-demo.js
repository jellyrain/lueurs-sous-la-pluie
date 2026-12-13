async function json(url) {
	const response = await fetch(url, {
		credentials: "same-origin",
		cache: "no-store",
	});
	if (!response.ok)
		throw new Error(
			`请求失败（HTTP ${response.status}），请重新登录或检查配置。`,
		);
	return response.json();
}

async function start() {
	const status = document.querySelector("#status");
	const scan = document.querySelector("#scan");
	try {
		const member = await json("/api/me");
		const config = await json("/api/jssdk/config");
		const ww = globalThis.ww;
		if (!ww) throw new Error("未能载入企业微信 SDK，请检查网络。");
		ww.register({
			corpId: config.corpId,
			jsApiList: ["scanQRCode"],
			async getConfigSignature(url) {
				return json(
					`/api/jssdk/signature?url=${encodeURIComponent(url.split("#")[0])}`,
				);
			},
			onConfigFail() {
				status.textContent = "客户端授权失败，请核对可信域名和当前页面 URL。";
			},
		});
		status.textContent = `已登录：${member.userid}。请在企业微信中点击扫码。`;
		scan.disabled = false;
		scan.addEventListener("click", async () => {
			scan.disabled = true;
			try {
				const result = await ww.scanQRCode({
					needResult: 1,
					scanType: ["qrCode", "barCode"],
				});
				document.querySelector("#result").textContent =
					result.resultStr ?? "未返回扫码结果";
			} catch {
				status.textContent =
					"扫码未完成，请检查客户端支持、授权状态或是否取消操作。";
			} finally {
				scan.disabled = false;
			}
		});
	} catch (error) {
		status.textContent = error.message;
	}
}
start();
