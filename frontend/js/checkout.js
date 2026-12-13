import {
  $,
  state as s,
  act,
  forms,
  pages,
  btn,
  icon,
  api,
  go,
  toast,
  esc,
  select,
  empty,
  confirmAction,
  requireLogin,
  date,
  money,
  pretty,
  photo,
} from "./api.js";
import { quote, summary, coupon, sync } from "./cart.js";
import { address, addressForm } from "./auth.js";
const steps = ["Address", "Shipping", "Payment", "Review", "Confirmation"];
const progress = (n) =>
  '<div class="progress">' +
  steps
    .map(
      (t, i) => `<span class="${i <= n ? "done" : ""}">${i + 1}. ${t}</span>`,
    )
    .join("") +
  "</div>";
const items = (o) =>
  o.items
    .map(
      (i) =>
        `<div class="line cartline">${photo(i.image)}<div>${esc(i.name)}${i.variant ? " · " + esc(i.variant) : ""}<br>${i.quantity} × ${money(i.price)}</div></div>`,
    )
    .join("");
pages.checkout = async () => {
  if (!requireLogin(() => act.route())) return empty("Sign in to continue");
  if (!s.cart.length) return empty("Your cart is empty");
  let c = (s.checkout ??= { step: 0, method: "COD", shipping: "STANDARD" });
  let addresses = await api("addresses"),
    a = addresses.find((a) => a.id === c.addressId) || addresses[0];
  if (!a) c.step = 0;
  let n = c.step,
    q;
  try {
    q = await quote();
  } catch (e) {
    return (
      '<h1>Checkout</h1><p class="error">' +
      esc(e.message) +
      "</p>" +
      btn("cart", "Review cart")
    );
  }
  const content = [
    select(
      "addressId",
      "Delivery address",
      addresses.map((a) => [a.id, address(a)]),
      a?.id,
    ) + btn("address", "Add new address", "", "link"),
    select(
      "shipping",
      "Shipping method",
      [
        ["STANDARD", "Standard · 3–5 days"],
        ["EXPRESS", "Express · 1–2 days · ₹149"],
      ],
      c.shipping,
    ),
    select(
      "method",
      "Payment method",
      [
        ["COD", "Cash on delivery"],
        ["CARD", "Simulated card"],
        ["UPI", "Simulated UPI"],
      ],
      c.method,
    ) +
      '<label class="row"><input type="checkbox" name="fail"> Simulate a declined card or UPI payment</label>',
    `<strong>${a ? address(a) : ""}</strong><p>${pretty(c.shipping)} delivery · ${c.method}</p>${items(q)}`,
  ];
  return `<h1>Checkout</h1>${progress(n)}<div class="split account"><div class="panel stack"><h2>${steps[n]}</h2>${!a ? addressForm() : `<form id="checkout">${content[n]}<p>Demo checkout. No real payments or payment credentials.</p><div class="row">${n ? btn("back", "Back", "", "btn alt") : ""}<button class="btn">${n === 3 ? "Place order" : "Continue"}</button></div></form>`}</div><div class="panel"><h2>Order summary</h2>${coupon()}${summary(q)}</div></div>`;
};
act.back = () => {
  s.checkout.step--;
  return act.route();
};
forms.checkout = async (b) => {
  let c = s.checkout;
  if (c.step < 3) {
    if (c.step === 2) c.fail = !!b.fail;
    Object.assign(c, b);
    c.addressId = +c.addressId;
    c.fail = !!c.fail;
    s.shipping = c.shipping;
    c.step++;
    return act.route();
  }
  let o = await api("orders", "POST", cWithCoupon(c));
  s.checkout = null;
  s.coupon = sessionStorage.coupon = "";
  s.shipping = "STANDARD";
  await sync();
  go("confirmation/" + o.id);
};
function cWithCoupon({ method, addressId, fail, shipping }) {
  return { method, addressId, fail, shipping, coupon: s.coupon };
}
pages.confirmation = async (id) => {
  if (!requireLogin(() => act.route())) return "";
  let o = await api("orders/" + id);
  return (
    progress(4) +
    empty(
      "Order #" + o.id + " received · " + money(o.total),
      "#order/" + o.id,
      "Track order",
    )
  );
};
export const statuses = [
  "PENDING",
  "CONFIRMED",
  "PROCESSING",
  "SHIPPED",
  "OUT_FOR_DELIVERY",
  "DELIVERED",
  "CANCELLED",
];
pages.orders = async () => {
  if (!requireLogin(() => act.route()))
    return empty("Sign in to see your orders");
  let data = await api("orders");
  return (
    "<h1>My orders</h1>" +
    (data.length
      ? data
          .map(
            (o) =>
              `<a class="line between" href="#order/${o.id}"><div>Order #${o.id}<p>${date(o.created_at)}</p></div><span class="chip">${pretty(o.status)}</span><strong>${money(o.total)} →</strong></a>`,
          )
          .join("")
      : empty("No orders yet"))
  );
};
act.cancel = (id) =>
  confirmAction("Cancel order #" + Number(id) + "?", async () => {
    await api("orders/" + id + "/cancel", "POST");
    await act.route();
  });
act.print = () => window.print();
export function order(o, admin = false) {
  let n = statuses.indexOf(o.status);
  return `<div class="between"><h1>Order #${o.id}</h1>${btn("print", icon("printer", 16) + " Print summary", "", "btn alt")}</div><p>${date(o.created_at)} · ${pretty(o.status)}</p>${
    n === 6
      ? ""
      : '<div class="progress">' +
        statuses
          .slice(0, 6)
          .map(
            (v, i) =>
              `<span class="${i <= n ? "done" : ""}">${pretty(v)}</span>`,
          )
          .join("") +
        "</div>"
  }
<div class="split account"><div class="panel"><h2>Items</h2>${items(o)}${summary(o)}</div><div class="panel stack"><h2>Delivery</h2>${esc(o.address)}<p>${pretty(o.shipping_method)} · ${o.method} · ${pretty(o.payment)}</p>
${admin && n < 5 ? `<form id="status" data-id="${o.id}">${select("status", "Update status", [statuses[n + 1], ...(n < 3 ? ["CANCELLED"] : [])])}<button class="btn">Save status</button></form>` : !admin && n < 3 ? btn("cancel", "Cancel order", o.id, "btn alt") : ""}</div></div>`;
}
pages.order = async (id) => {
  if (!requireLogin(() => act.route())) return "";
  return (
    '<a class="link" href="#orders">← My orders</a>' +
    order(await api("orders/" + id))
  );
};
