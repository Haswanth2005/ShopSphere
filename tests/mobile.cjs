const { chromium } = require("playwright-core"),
  assert = require("node:assert/strict"),
  crypto = require("crypto");
(async () => {
  const browser = await chromium.launch({ channel: "chrome", headless: true });
  try {
    let p = await browser.newPage({
      viewport: { width: 375, height: 812 },
      reducedMotion: "reduce",
    });
    p.setDefaultTimeout(4000);
    const errors = [];
    p.on("pageerror", (e) => errors.push(e.message));
    p.on("response", (r) => {
      if (r.status() >= 400) errors.push(r.status() + " " + r.url());
    });
    let click = (sel) => p.locator(sel).first().click(),
      wait = (sel) => p.waitForSelector(sel);
    async function fit(route) {
      await p.goto("http://localhost:8080/#" + route);
      await p.waitForTimeout(500);
      let width = await p.evaluate(() => document.documentElement.scrollWidth);
      console.log(route, width);
      assert.equal(width, 375);
    }
    await p.goto("http://localhost:8080/", { waitUntil: "networkidle" });
    await click(".hero .btn");
    await wait("#purchase");
    assert(p.url().endsWith("/11"));
    await click("#purchase .btn");
    await click("[data-do=more]");
    await p.waitForFunction(
      () => document.querySelector("#cc").textContent === "2",
    );
    await click('dialog a[href="#checkout"]');
    await wait("#login");
    await click("[data-do=register]");
    let pass = "Aa1!" + crypto.randomUUID();
    for (let [k, v] of Object.entries({
      name: "Mobile Demo",
      email: crypto.randomUUID() + "@example.test",
      password: pass,
      confirm: pass,
    }))
      await p.fill("#register [name=" + k + "]", v);
    await click("#register button.btn");
    await wait("#address");
    assert.equal(await p.textContent("#cc"), "2");
    console.log("Guest merge OK");
    await fit("shop");
    await click("summary");
    await p.selectOption("[name=category]", "4");
    await p.fill("[name=max]", "20000");
    await click("#filters button");
    await p.waitForFunction(() => location.hash.includes("max=20000"));
    await wait(".catalog article");
    await click("[data-do=view]");
    await wait(".grid.list");
    console.log("Mobile catalogue OK");
    await click("header [data-do=account]");
    await click("[data-do=logout]");
    await wait(".hero");
    await click("header [data-do=account]");
    await p.fill("#login [name=email]", "admin@shopsphere.test");
    await p.fill("#login [name=password]", process.env.ADMIN_PASSWORD);
    await click("#login button.btn");
    await wait("#monthly");
    await fit("admin/dashboard");
    await fit("admin/products");
    await fit("admin/orders");
    await fit("admin/inventory");
    console.log(errors);
    assert.deepEqual(errors, []);
  } finally {
    await browser.close();
  }
})().catch((e) => {
  console.error(e.message);
  process.exitCode = 1;
});
