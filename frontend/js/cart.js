import {
  $,
  state as s,
  act,
  forms,
  api,
  btn,
  modal,
  esc,
  icon,
  money,
  toast,
  empty,
  go,
  requireLogin,
} from "./api.js";
import { counts } from "../components/shell.js";
export const lines = () =>
  s.cart.map(({ productId, quantity, variant }) => ({
    productId,
    quantity,
    variant,
  }));
export const quote = () =>
  api("quote", "POST", {
    items: lines(),
    coupon: s.coupon,
    shipping: s.shipping,
  });
export const coupon = () =>
  `<form id="coupon" class="inline"><input name="code" aria-label="Coupon" value="${esc(s.coupon)}" placeholder="Coupon code"><button class="btn alt">Apply</button>${s.coupon ? btn("uncoupon", icon("x", 16), "", "plain", "Remove coupon") : ""}</form>`;
export const summary = (q) =>
  `<div class="totals">${["subtotal", "discount", "shipping", "tax", "total"].map((k) => `<div class="between"><span>${k === "tax" ? "Tax (5%)" : k}</span><strong>${k === "discount" ? "−" : ""}${money(q[k])}</strong></div>`).join("")}</div>`;
export async function sync() {
  if (s.me) {
    [s.cart, s.wish] = await Promise.all([api("cart"), api("wishlist")]);
  } else {
    s.cart = JSON.parse(localStorage.cart || "[]");
    s.wish = JSON.parse(localStorage.wish || "[]");
  }
  counts();
}
export async function merge() {
  const cart = JSON.parse(localStorage.cart || "[]");
  if (cart.length) {
    await api("cart/merge", "POST", { items: cart });
    delete localStorage.cart;
  }
  for (let p of JSON.parse(localStorage.wish || "[]"))
    await api("wishlist/items", "POST", { productId: p.id });
  delete localStorage.wish;
  await sync();
}
act.putCart = async (item) => {
  if (s.me) await api("cart/items", "POST", item);
  else {
    const p = await api("products/" + item.productId);
    let next = structuredClone(s.cart),
      line = next.find(
        (x) => x.productId === p.id && x.variant === item.variant,
      );
    if (line) line.quantity += item.quantity;
    else
      next.push({
        ...item,
        name: p.name,
        price: p.price,
        image: p.image,
        stock: p.stock,
        id: crypto.randomUUID(),
      });
    await api("quote", "POST", { items: next });
    localStorage.cart = JSON.stringify(next);
  }
  await sync();
};
act.add = async (id) => {
  let p = await api("products/" + id);
  if (p.variants.length) {
    await act.quick(id);
    return;
  }
  await act.putCart({ productId: p.id, quantity: 1, variant: "" });
  toast("Added to cart");
  if (location.hash === "#wishlist") await act.wish(id);
};
act.cart = async () => {
  if (!s.cart.length) {
    s.coupon = sessionStorage.coupon = "";
    return modal("Your cart", empty("Your bag is empty"), true);
  }
  let q, err;
  try {
    q = await quote();
    for (let x of s.cart) {
      let row = q.items.find((p) => p.id === x.productId);
      if (row) {
        x.price = row.price;
        x.name = row.name;
        x.image = row.image;
      }
    }
  } catch (e) {
    err = e.message;
  }
  modal(
    "Your cart",
    s.cart
      .map(
        (x) =>
          `<div class="cartline line"><img src="${esc(x.image)}" alt=""><div><a href="#product/${x.productId}">${esc(x.name)}</a><p>${esc(x.variant)} ${money(x.price)}</p><div class="row">${btn("less", "−", x.id, "round", "Decrease quantity")}${x.quantity}${btn("more", "+", x.id, "round", "Increase quantity")}${btn("move", icon("heart", 17), x.id, "link", "Move to wishlist")}${btn("remove", icon("trash-2", 17), x.id, "plain", "Remove item")}</div></div></div>`,
      )
      .join("") +
      coupon() +
      (q
        ? summary(q) +
          `<a class="btn" href="#checkout">Proceed to Checkout ${icon("arrow-right", 17)}</a>`
        : `<p class="error">${esc(err)}</p>`) +
      '<a class="center" href="#shop">Continue Shopping</a>',
    true,
  );
};
for (let [k, d] of Object.entries({
  less: -1,
  more: 1,
  remove: -100,
  move: -100,
}))
  act[k] = async (id) => {
    let x = s.cart.find((x) => x.id == id),
      n = x.quantity + d;
    if (k === "move" && !s.wish.some((w) => w.id === x.productId))
      await act.wish(x.productId);
    if (s.me)
      await api(
        "cart/items/" + id,
        n < 1 ? "DELETE" : "PUT",
        n < 1 ? undefined : { quantity: n },
      );
    else {
      let next = s.cart.filter((y) => y !== x);
      if (n > 0) {
        next.push({ ...x, quantity: n });
        await api("quote", "POST", { items: next });
      }
      localStorage.cart = JSON.stringify(next);
    }
    await sync();
    await act.cart();
  };
forms.coupon = async (b) => {
  let old = s.coupon;
  s.coupon = b.code.trim().toUpperCase();
  try {
    await quote();
  } catch (e) {
    s.coupon = old;
    throw e;
  }
  sessionStorage.coupon = s.coupon;
  if ($("dialog").open) return act.cart();
  return act.route();
};
act.uncoupon = () => forms.coupon({ code: "" });
