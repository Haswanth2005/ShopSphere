const { chromium } = require("playwright-core");
const { randomUUID } = require("node:crypto");
const assert = require("node:assert/strict");
const root = "http://localhost:8080/";
(async () => {
  const browser = await chromium.launch({ channel: "chrome", headless: true });
  const errors = [];
  async function tab() {
    let p = await browser.newPage({
      viewport: { width: 1440, height: 960 },
      reducedMotion: "reduce",
    });
    p.setDefaultTimeout(5500);
    p.on("pageerror", (e) => errors.push(e.message));
    p.on("response", (r) => {
      if (r.status() >= 400) errors.push(r.status() + " " + r.url());
    });
    await p.goto(root, { waitUntil: "networkidle" });
    return p;
  }
  let p = await tab(),
    admin;
  const click = (selector) => p.locator(selector).first().click();
  const fill = async (selector, values) => {
    for (const [name, value] of Object.entries(values))
      await p.locator(selector + ' [name="' + name + '"]').fill(value);
  };
  const shot = async (name) => {
    await p.waitForLoadState("networkidle");
    await p.evaluate(() => document.fonts.ready);
    await p.waitForSelector('#toast.show',{state:'hidden'});
    await p.screenshot({ path: "screenshots/" + name + ".png" });
  };
  const fit = async () =>
    assert(
      await p.evaluate(
        () => document.documentElement.scrollWidth <= innerWidth,
      ),
    );
  try {
    for (const width of [375, 768, 1024, 1440]) {
      await p.setViewportSize({ width, height: width === 375 ? 812 : 960 });
      await fit();
      await shot("home-" + width);
    }
    await click('[data-do=chat]');
    await fill('#ask',{message:'Show smartphones under ₹20,000'});
    await click('#ask button');
    await p.waitForSelector('.messages .cartline');
    await shot("assistant");
    await click('[data-do=hideChat]');
    let password = "Ss9!" + randomUUID(),
      email = "shop-" + randomUUID() + "@example.test";
    await click("[data-do=account]");
    await click("[data-do=register]");
    await fill("#register", {
      name: "Demo Shopper",
      email,
      password,
      confirm: password,
    });
    await click("#register button.btn");
    await p.waitForSelector("dialog", { state: "hidden" });
    await click("[data-do=account]");
    await click("[data-do=logout]");
    await p.waitForSelector("dialog", { state: "hidden" });
    await click("[data-do=account]");
    await fill("#login", { email, password });
    await click("#login button.btn");
    await p.waitForSelector("dialog", { state: "hidden" });
    console.log("Registered and signed in");
    await fill("#search", { q: "headphones" });
    await p.waitForSelector("#suggest a");
    await p.keyboard.press("Enter");
    await p.waitForSelector(".catalog article");
    await shot("catalog");
    await click("article .fav");
    await p.waitForSelector(".fav.saved");
    await click("article h3 a");
    await p.waitForSelector("#purchase");
    await shot("product");
    await click("#purchase .btn");
    await fill("#coupon", { code: "WELCOME10" });
    await click("#coupon button");
    await p.waitForFunction(() => sessionStorage.coupon === "WELCOME10");
    await shot("cart");
    await click('dialog a[href="#checkout"]');
    await fill("#address", {
      name: "Demo Shopper",
      street: "11 Demo Road",
      phone: "0000000000",
      city: "Mumbai",
      state: "Maharashtra",
      pin: "400001",
    });
    await click("#address button");
    await p.waitForSelector("[name=addressId]");
    await click("#checkout button.btn:not(.alt)");
    await p.waitForSelector("[name=shipping]");
    await click("#checkout button.btn:not(.alt)");
    await p.selectOption("[name=method]", "UPI");
    await click("#checkout button.btn:not(.alt)");
    await p.waitForSelector("#checkout .cartline");
    await shot("checkout");
    await click("#checkout button.btn:not(.alt)");
    await p.waitForURL(/#confirmation/);
    let id = p.url().split("/").pop();
    console.log("Coupon and simulated UPI checkout", id);
    await click(".empty a");
    await click('main a[href="#orders"]');
    await click('main a[href="#order/' + id + '"]');
    await p.waitForSelector(".progress");
    let buyer = p;
    p = admin = await tab();
    await click("[data-do=account]");
    await fill("#login", {
      email: "admin@shopsphere.test",
      password: process.env.ADMIN_PASSWORD,
    });
    await click("#login button.btn");
    await p.waitForSelector("#monthly");
    await p.waitForFunction(() => window.Chart?.getChart("monthly"));
    await p.waitForTimeout(3600);
    await shot("dashboard");
    await click('a[href="#admin/orders"]');
    await click('a[href="#admin/orders?id=' + id + '"]');
    await click("#status button");
    await p.waitForSelector("#status option[value=PROCESSING]", {
      state: "attached",
    });
    p = buyer;
    await p.reload({ waitUntil: "networkidle" });
    await p.waitForSelector(".progress .done:nth-child(2)");
    await shot("tracking");
    console.log("Confirmed status verified in customer history");
    for (let route of [
      "#shop",
      "#product/11",
      "#account",
      "#wishlist",
      "#orders",
    ]) {
      await p.setViewportSize({ width: 375, height: 812 });
      await p.goto(root + route);
      await p.waitForTimeout(450);
      await fit();
    }
    p = admin;
    for (let section of [
      "products",
      "categories",
      "brands",
      "customers",
      "inventory",
      "coupons",
    ]) {
      await click('a[href="#admin/' + section + '"]');
      await p.waitForSelector("tbody td");
      console.log("Admin", section);
    }
    assert.deepEqual(errors, []);
  } catch (e) {
    console.log(
      errors,
      await p
        .locator("body")
        .innerText()
        .then((t) => t.slice(-700)),
    );
    throw e;
  } finally {
    await browser.close();
  }
})().catch((e) => {
  console.error(e.message);
  process.exitCode = 1;
});
