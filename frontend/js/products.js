import {
  $,
  state as s,
  act,
  forms,
  pages,
  icon,
  esc,
  photo,
  btn,
  money,
  api,
  empty,
  select,
  field,
  ids,
  go,
  modal,
  requireLogin,
  toast,
  date,
  title,
} from "./api.js";
const discount = (p) => Math.round(100 * (1 - p.price / p.original));
const price = (p) =>
  `<div class="price">${money(p.price)} ${discount(p) ? `<del>${money(p.original)}</del><small>${discount(p)}% off</small>` : ""}</div>`;
const rating = (p) =>
  `<span class="rating">${icon("star", 15)} ${p.rating || "New"} <span>(${p.reviews})</span></span>`;
const heart = (p) =>
  btn(
    "wish",
    icon("heart", 19),
    p.id,
    "round fav " + (s.wish.some((x) => x.id == p.id) ? "saved" : ""),
    "Toggle wishlist",
  );
export const grid = (items, list = false) =>
  items.length
    ? `<div class="grid ${list ? "list" : ""}">${items
        .map(
          (
            p,
          ) => `<article><div class="pic"><a href="#product/${p.id}">${photo(p.image, p.name)}</a>${heart(p)}${btn("quick", icon("eye", 16) + " Quick View", p.id, "quick")}</div>
<div class="info"><div class="between"><small>${esc(p.brand)}</small>${rating(p)}</div><h3><a href="#product/${p.id}">${esc(p.name)}</a></h3>${price(p)}<div class="between"><small class="${p.stock && p.active ? "stock" : "error"}">${p.stock && p.active ? "In stock" : "Sold out"}</small>${p.stock && p.active ? btn("add", icon("shopping-bag", 16) + " Add to Cart", p.id, "link") : ""}</div></div></article>`,
        )
        .join("")}</div>`
    : empty("No products here yet");
let list = false;
const query = () =>
  Object.fromEntries(new URLSearchParams(location.hash.split("?")[1]));
const url = (f) =>
  "shop?" +
  new URLSearchParams(
    Object.entries(f).filter(([k, v]) => v !== "" && v != null),
  );
act.removeFilter = (k) => go(url({ ...query(), [k]: "", page: "" }));
act.view = () => {
  list = !list;
  return act.route();
};
forms.filters = (b) => go(url({ ...b, sort: $("#sort").value }));
pages.shop = async () => {
  const f = query(),
    { items, total, size, page } = await api(
      "products?" + new URLSearchParams(f),
    ),
    count = Math.ceil(total / size);
  let name = f.q
    ? "Results for “" + esc(f.q) + "”"
    : esc(s.categories.find((c) => c.id == f.category)?.name || "All Products");
  let filters =
    field("q", "Search", "search", f.q, "") +
    select(
      "category",
      "Category",
      [["", "All categories"], ...ids(s.categories)],
      f.category,
    ) +
    select("brand", "Brand", [["", "All brands"], ...ids(s.brands)], f.brand) +
    '<div class="split">' +
    field("min", "Min ₹", "number", f.min, 'min="0"') +
    field("max", "Max ₹", "number", f.max, 'min="0"') +
    "</div>" +
    select(
      "rating",
      "Rating",
      [
        ["", "Any rating"],
        [4, "4 stars & up"],
        [3, "3 stars & up"],
      ],
      f.rating,
    ) +
    select(
      "discount",
      "Discount",
      [
        ["", "Any discount"],
        ...[10, 20, 30, 40].map((x) => [x, x + "% or more"]),
      ],
      f.discount,
    ) +
    `<label class="row"><input type="checkbox" name="stock" ${f.stock ? "checked" : ""}> In stock only</label><button class="btn">Apply filters</button>`;
  return `<div class="crumb"><a href="#home">Home</a> / Shop</div><div class="between"><h1>${name} <small>(${total})</small></h1><div class="row">${select(
    "sort",
    "",
    [
      ["", "Trending"],
      ["popular", "Popularity"],
      ["new", "Newest"],
      ["rating", "Top rated"],
      ["low", "Price ↑"],
      ["high", "Price ↓"],
    ],
    f.sort,
    'id="sort" aria-label="Sort"',
  )}${btn("view", icon(list ? "layout-grid" : "list"), "", "round", "Switch layout")}</div></div>
<div class="catalog"><details ${innerWidth >= 768 ? "open" : ""}><summary>Filters</summary><form id="filters">${filters}<a href="#shop">Clear all</a></form></details><div>
<div class="chips">${Object.entries(f)
    .filter(([k]) => !["sort", "page", "size"].includes(k))
    .map(([k, v]) =>
      btn(
        "removeFilter",
        esc(
          { category: s.categories, brand: s.brands }[k]?.find((x) => x.id == v)
            ?.name || k + " " + v,
        ) + icon("x", 14),
        k,
        "chip",
      ),
    )
    .join("")}</div>
${grid(items, list)}<div class="pages">${Array.from({ length: count }, (_, i) => `<a class="${page === i + 1 ? "btn" : "round"}" href="#${url({ ...f, page: i + 1 })}">${i + 1}</a>`).join("")}</div></div></div>`;
};
document.addEventListener("change", (e) => {
  if (e.target.id === "sort")
    go(url({ ...query(), sort: e.target.value, page: "" }));
});
const details = (
  p,
  quick = false,
) => `<section class="details"><div><div class="zoom">${photo(p.image, p.name)}</div><div class="row">${p.images.map((x) => btn("thumb", photo(x, p.name), x, "thumb")).join("")}</div></div>
<div><div class="between"><strong class="link">${esc(p.brand)}</strong>${heart(p)}</div><h1>${esc(p.name)}</h1>${rating(p)} ${price(p)}<p>${esc(p.description)}</p>
<form id="purchase"><input type="hidden" name="productId" value="${p.id}"><div class="row">${
  p.variants.length
    ? select(
        "variant",
        "Option",
        p.variants.map((v) => [v, v]),
      )
    : ""
}${field("quantity", "Quantity", "number", 1, 'required min="1" max="' + Math.min(99, p.stock) + '"')}<span class="stock">${p.stock ? p.stock + " available" : "Sold out"}</span></div>
${p.stock ? '<div class="row"><button class="btn">Add to Cart</button><button class="btn dark" value="buy">Buy Now</button></div>' : ""}</form>
<p>Standard delivery in 3–5 days · 7-day returns</p><strong>Specifications</strong><p>${esc(p.specs)}</p>${quick ? `<a class="link" href="#product/${p.id}">View full details →</a>` : ""}</div></section>`;
act.thumb = (url) =>
  ($(".zoom img", $("dialog").open ? $("dialog") : document).src = url);
act.quick = async (id) => {
  modal("Quick View", details(await api("products/" + id), true));
  $("dialog").classList.add("wide");
};
forms.purchase = async (b, f, submit) => {
  await act.putCart({
    productId: +b.productId,
    quantity: +b.quantity,
    variant: b.variant || "",
  });
  act.close();
  if (location.hash === "#wishlist" && s.wish.some((x) => x.id == b.productId))
    await act.wish(b.productId);
  if (submit.value === "buy") go("checkout");
  else act.cart();
};
pages.product = async (id) => {
  let [p, reviews, related] = await Promise.all(
    ["", "/reviews", "/related"].map((x) => api("products/" + id + x)),
  );
  let recent = [];
  if (s.me) {
    await api("recent/" + p.id, "POST");
    recent = (await api("recent")).filter((x) => x.id != id).slice(0, 4);
  } else {
    let old = JSON.parse(localStorage.recent || "[]").filter((x) => x.id != id);
    recent = old.slice(0, 4);
    localStorage.recent = JSON.stringify([p, ...recent]);
  }
  return (
    `<div class="crumb"><a href="#shop">Shop</a> / <a href="#shop?category=${p.category_id}">${esc(p.category)}</a> / ${esc(p.name)}</div>` +
    details(p) +
    title("Related products", "shop?category=" + p.category_id) +
    grid(related) +
    `<section class="section"><div class="between"><h2>Customer reviews</h2>${btn("review", "Write a review", p.id)}</div>${reviews.map((r) => `<div class="line"><strong>${esc(r.name)} · ${r.rating}/5</strong><p>${esc(r.body)}</p><small>${date(r.created_at)}</small></div>`).join("") || "<p>Be the first to review this product.</p>"}</section>` +
    (recent.length ? title("Recently viewed", "shop") + grid(recent) : "")
  );
};
act.review = (id, r = {}) => {
  if (requireLogin())
    modal(
      "Your review",
      `<form id="review" data-path="${r.id ? "reviews/" + r.id : "products/" + id + "/reviews"}">${select("rating", "Rating", [5, 4, 3, 2, 1], r.rating)}<label>Review<textarea required name="body" maxlength="1500">${esc(r.body)}</textarea></label><button class="btn">Save review</button></form>`,
    );
};
forms.review = async (b, f) => {
  await api(
    f.dataset.path,
    f.dataset.path.startsWith("reviews") ? "PUT" : "POST",
    b,
  );
  act.close();
  toast("Review saved");
  await act.route();
};
