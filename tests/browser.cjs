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
  assert.equal(await page.locator("html").getAttribute("lang"), "en");
  await page.getByText("Find what you need.", { exact: true }).waitFor();
  await click(page, "Sign in");
  await click(page, "Create account");
  await fill(page, "Username", name + suffix);
  await fill(page, "Email", name + suffix + "@example.org");
  await fill(page, "Password", password);
  await click(page, "Sign up");
  await page.getByLabel("Profile", { exact: true }).waitFor();
  await click(page, "Post a listing");
  await fill(page, "Listing title", name + suffix);
  await fill(page, "Description", "In good condition");
  await click(page, "Save listing");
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
    await click(a, "Explore");
    await fill(a, "Search listings", "Lens" + suffix);
    await a.locator(".product h3").first().click();
    await click(a, "Make an offer");
    await a.getByRole("checkbox").first().check();
    await click(a, "Send offer");
    await a.getByText("Pending", { exact: true }).waitFor();
    await click(b, "My trades");
    await click(b, "Refresh");
    await click(b, "Accept");
    await b.getByText("Awaiting shipment", { exact: true }).first().waitFor();
    for (const p of [a, b]) {
      await click(p, "Refresh");
      await fill(p, "Tracking number", p === a ? "TR123" : "TR456");
      await click(p, "Save tracking number");
      await p.getByText(/Your tracking number · TR/).waitFor();
    }
    for (const p of [a, b]) {
      await click(p, "Refresh");
      await click(p, "Confirm receipt");
      await p.getByText(/Waiting for the other person|^Completed$/).waitFor();
    }
    await click(b, "Submit review");
    await b.getByText(/Your rating/).waitFor();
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
