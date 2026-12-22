const { chromium } = require("playwright");
const assert = require("node:assert/strict");
const { randomBytes } = require("node:crypto");
const url = process.env.TEST_URL;
const suffix = randomBytes(4).toString("hex");
const password = randomBytes(12).toString("hex");
const click = (p, name) => p.getByRole("button", { name, exact: true }).first().click();
const fill = (p, name, text) => p.getByLabel(name, { exact: true }).fill(text);
async function member(page, name) {
  page.setDefaultTimeout(6000);
  page.on("pageerror", (e) => {
    throw e;
  });
  page.on("response", (r) => {
    if (r.status() >= 400) console.error(r.status(), r.url());
  });
  await page.goto(url);
  await click(page, "Giriş yap");
  await click(page, "Hesap oluştur");
  await fill(page, "Kullanıcı adı", name + suffix);
  await fill(page, "E-posta", name + suffix + "@example.org");
  await fill(page, "Parola", password);
  await click(page, "Üye ol");
  await page.getByLabel("Profil", { exact: true }).waitFor();
  await click(page, "İlan ver");
  await fill(page, "İlan başlığı", name + suffix);
  await fill(page, "Açıklama", "İyi durumda");
  await click(page, "İlanı kaydet");
  await page
    .getByText(name + suffix, { exact: true })
    .first()
    .waitFor();
  assert(await page.evaluate(() => document.body.scrollWidth <= innerWidth));
}
async function main() {
  const opts = { headless: true };
  if (process.env.PORTABLE_CHROME) {
    const bin = require("@sparticuz/chromium");
    opts.executablePath = await bin.executablePath();
    opts.args = bin.args.filter((a) => a !== "--single-process");
  }
  const browser = await chromium.launch(opts);
  const a = await browser.newPage({ viewport: { width: 390, height: 844 } });
  const b = await browser.newPage();
  try {
    await member(b, "Lens");
    await member(a, "Camera");
    await click(a, "Keşfet");
    await fill(a, "İlan ara", "Lens" + suffix);
    await a.locator(".product h3").first().click();
    await click(a, "Takas teklif et");
    await a.getByRole("checkbox").first().check();
    await click(a, "Teklifi gönder");
    await a.getByText("Beklemede", { exact: true }).waitFor();
    await click(b, "Takaslarım");
    await click(b, "Yenile");
    await click(b, "Kabul et");
    await b.getByText("Kargo bekleniyor", { exact: true }).first().waitFor();
    for (const p of [a, b]) {
      await click(p, "Yenile");
      await fill(p, "Takip kodu", p === a ? "TR123" : "TR456");
      await click(p, "Kodu kaydet");
      await p.getByText(/Gönderim kodun · TR/).waitFor();
    }
    for (const p of [a, b]) {
      await click(p, "Yenile");
      await click(p, "Teslim aldım");
      await p.getByText(/Karşı tarafın onayı|^Tamamlandı$/).waitFor();
    }
    await click(b, "Değerlendir");
    await b.getByText(/Verdiğin puan/).waitFor();
    assert(await a.evaluate(() => document.body.scrollWidth <= innerWidth));
    console.log("PASS mobile and desktop exchange");
  } catch (e) {
    for (const p of [a, b]) console.log((await p.locator("body").innerText()).slice(0, 400));
    throw e;
  } finally {
    await browser.close();
  }
}
main().catch((e) => {
  console.error(e.message);
  process.exitCode = 1;
});
