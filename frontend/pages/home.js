import {
  $,
  state as s,
  act,
  pages,
  btn,
  icon,
  esc,
  title,
  api,
  photo,
  icons,
} from "../js/api.js";
import { grid } from "../js/products.js";
import { short } from "../components/shell.js";
const slides = [
  [
    "The audio edit",
    "Sound without",
    "limits.",
    "Discover premium headphones with immersive sound.",
    "shop?q=headphones",
    "shop?category=1",
    0,
  ],
  [
    "Fresh drops",
    "Find your",
    "stride.",
    "Explore sneakers made for everyday movement.",
    "shop?q=sneakers",
    "shop?category=3",
    3,
  ],
];
let index = 0;
function hero() {
  let [k, a, b, p, link, shop, img] = slides[index];
  const category = s.categories.find(
    (c) => c.name === (index ? "Footwear" : "Electronics"),
  );
  shop = category ? "shop?category=" + category.id : "shop";
  if (s.campaign?.[index]) link = "product/" + s.campaign[index].id;
  return `<section class="hero slide${img}"><div class="copy"><div class="eyebrow"><i></i>${k}</div><h1>${a}<br><em>${b}</em></h1><p>${p}</p><div class="row"><a class="btn" href="#${link}">Shop Now ${icon("arrow-right", 18)}</a><a class="btn alt" href="#${shop}">Explore Collection</a></div></div>
<div class="dots">${slides.map((_, i) => btn("slide", "", i, i === index ? "selected" : "", "Show slide " + (i + 1))).join("")}</div><div class="arrows">${btn("slide", icon("arrow-left"), 1 - index, "round", "Previous slide")}${btn("slide", icon("arrow-right"), 1 - index, "round", "Next slide")}</div></section>`;
}
act.slide = (id) => {
  index = +id;
  $(".hero").outerHTML = hero();
  icons();
};
pages.home = async () => {
  index = 0;
  let lists = await Promise.all(
    [
      "/trending?",
      "?sort=popular&",
      "?sort=new&",
      "?discount=30&",
      "?q=Airwave+Max+Headphones&stock=1&sort=low&",
      "?q=Court+Retro+Sneakers&stock=1&sort=low&",
    ].map((x) => api("products" + x + "size=4")),
  );
  s.campaign = [lists[4].items[0], lists[5].items[0]];
  return (
    hero() +
    title("Shop by Category", "categories") +
    `<section class="categories">${s.categories
      .slice(0, 8)
      .map(
        (c) =>
          `<a href="#shop?category=${c.id}">${photo(c.image)}${esc(short(c))}</a>`,
      )
      .join("")}</section>` +
    title("Trending Now", "shop") +
    grid(lists[0].items) +
    `<section class="promos">${s.offers
      .slice(0, 2)
      .map(
        (c) =>
          `<a href="#shop?discount=10"><small>LIMITED OFFER · ${esc(c.code)}</small><h2>Save ${c.kind === "FIXED" ? "₹" + c.amount : c.amount + "%"} on orders from ₹${c.minimum}</h2>Shop deals ${icon("arrow-up-right", 16)}</a>`,
      )
      .join("")}</section>` +
    title("Best Sellers", "shop?sort=popular") +
    grid(lists[1].items) +
    title("New Arrivals", "shop?sort=new") +
    grid(lists[2].items) +
    title("Limited-time Offers", "shop?discount=30") +
    grid(lists[3].items) +
    `<section class="testimonials"><h2>From our shoppers</h2><div class="split"><blockquote>“The comparison made it easy to narrow down my next pair of headphones.”<p>Riya · Bengaluru</p></blockquote><blockquote>“I saved my favourites and checked out on my phone in minutes.”<p>Kabir · Pune</p></blockquote></div></section><div class="benefits">${[
      ["shield-check", "Secure checkout"],
      ["truck", "Free delivery over ₹999"],
      ["rotate-ccw", "7-day returns"],
    ]
      .map(([i, t]) => btn("policy", icon(i, 26) + t, "", "plain"))
      .join("")}</div>`
  );
};
pages.categories = () =>
  '<h1>Categories</h1><section class="categories">' +
  s.categories
    .map(
      (c) =>
        `<a href="#shop?category=${c.id}">${photo(c.image)}${esc(c.name)}</a>`,
    )
    .join("") +
  "</section>";
