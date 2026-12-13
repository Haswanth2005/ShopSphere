import {
  $,
  state as s,
  act,
  forms,
  esc,
  icon,
  btn,
  logo,
  api,
  photo,
  money,
  icons,
  go,
  toast,
  modal,
} from "../js/api.js";
const cats = () =>
  s.categories
    .map((c) => `<a href="#shop?category=${c.id}">${esc(c.name)}</a>`)
    .join("");
export function shell() {
  $("#promo").innerHTML =
    `${icon("truck", 17)} Free shipping on orders over ₹999 <span>|</span> <a href="#shop?discount=20">Shop deals ${icon("arrow-right", 14)}</a>${btn("dismiss", icon("x", 16), "", "plain", "Dismiss")}`;
  $("header").innerHTML =
    `<div class="wrap top">${logo}<form id="search" autocomplete="off">${icon("search", 21)}<input name="q" type="search" placeholder="Search for products, brands and more" aria-label="Search products"><div id="suggest"></div></form>
<div class="actions">${btn("account", icon("user-round", 23) + "<span>" + (s.me ? esc(s.me.name.split(" ")[0]) : "Account") + "</span>" + icon("chevron-down", 14), "", "plain", "Account")}
<a href="#wishlist" aria-label="Wishlist">${icon("heart", 23)}<b id="wc"></b><span>Wishlist</span></a>
${btn("cart", icon("shopping-bag", 22) + '<b id="cc"></b><span>Cart</span>', "", "plain", "Cart")}</div></div>
<div class="rule"><nav class="wrap">${btn("categories", icon("layout-grid", 18) + "All Categories" + icon("chevron-down", 15), "", "plain")}<i></i>
${s.categories
  .filter((c) => !c.parent_id && c.name !== "Smartphones")
  .slice(0, 7)
  .map((c) => `<a href="#shop?category=${c.id}">${esc(short(c))}</a>`)
  .join("")}
<a class="link deals" href="#shop?discount=20">${icon("badge-percent", 18)} Today's Deals</a></nav></div>`;
  $("footer").innerHTML =
    `<div class="wrap"><form id="newsletter" class="between"><div><h2>Stay in the loop</h2><p>Get new arrivals and exclusive offers in your inbox.</p></div><div class="row"><input type="email" name="email" required placeholder="Your email address" aria-label="Email address"><button class="btn">Subscribe</button></div></form><div class="foot"><div>${logo}<p>Everyday finds, all in one place.</p></div><div><strong>Shop</strong><a href="#shop">All products</a><a href="#shop?sort=new">New arrivals</a><a href="#shop?discount=20">Offers</a></div><div><strong>Account</strong><a href="#account">My profile</a><a href="#orders">Track orders</a><a href="#wishlist">Wishlist</a></div><div><strong>Help</strong>${btn("policy", "Shipping & returns", "", "plain")}${btn("policy", "Payments", "", "plain")}</div></div><p>© ShopSphere · Portfolio demonstration. Sample products, reviews and sales. No real payments.</p></div>`;
  counts();
  icons();
}
export const short = (c) =>
  ({
    "Home and Living": "Home & Living",
    "Beauty and Personal Care": "Beauty",
    "Sports and Fitness": "Sports",
  })[c.name] || c.name;
export function counts() {
  for (const [q, n] of [
    ["#cc", s.cart.reduce((a, b) => a + b.quantity, 0)],
    ["#wc", s.wish.length],
  ])
    if ($(q)) $(q).textContent = n || "";
}
act.dismiss = () => ($("#promo").hidden = true);
act.categories = () =>
  modal(
    "All categories",
    '<div class="menu"><a href="#shop">Shop all</a>' + cats() + "</div>",
  );
act.policy = () =>
  modal(
    "Shopping with us",
    "<p>Standard delivery takes 3–5 days and costs ₹79, free over ₹999. Express delivery takes 1–2 days and costs ₹149. Demo tax is 5% after discounts.</p><p>Return eligible items in their original condition within 7 days of delivery. This portfolio store simulates checkout only. No real payments, deliveries or returns take place.</p>",
  );
forms.newsletter = async (b) => {
  await api("newsletter", "POST", b);
  $("#newsletter").reset();
  toast("You’re on the list.");
};
forms.search = (b) => {
  $("#suggest").innerHTML = "";
  go("shop?q=" + encodeURIComponent(b.q));
};
let timer;
document.addEventListener("input", (e) => {
  if (e.target.name !== "q" || !e.target.closest("#search")) return;
  clearTimeout(timer);
  let q = e.target.value.trim();
  $("#suggest").innerHTML = "";
  if (!q) return;
  timer = setTimeout(async () => {
    try {
      let { items } = await api(
        "products/search?size=5&q=" + encodeURIComponent(q),
      );
      if ($("#search input")?.value.trim() === q)
        $("#suggest").innerHTML =
          items
            .map(
              (p) =>
                `<a href="#product/${p.id}">${photo(p.image)}${esc(p.name)} <strong>${money(p.price)}</strong></a>`,
            )
            .join("") || "<p>No matches found</p>";
    } catch (e) {
      toast(e.message);
    }
  }, 240);
});
document.addEventListener("click", (e) => {
  if (!e.target.closest("#search input") && $("#suggest"))
    $("#suggest").innerHTML = "";
});
document.addEventListener("keydown", (e) => {
  if (e.key === "Escape" && $("#suggest")) $("#suggest").innerHTML = "";
});
