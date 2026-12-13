import {
  $,
  state as s,
  act,
  forms,
  pages,
  field,
  btn,
  icon,
  api,
  go,
  toast,
  modal,
  esc,
  select,
  empty,
  confirmAction,
  requireLogin,
  date,
} from "./api.js";
import { sync, merge } from "./cart.js";
import { shell } from "../components/shell.js";
const password = (name = "password", label = "Password") =>
  `<div class="password">${field(name, label, "password", "", 'required minlength="8" maxlength="72"')}${btn("show", icon("eye", 18), "", "plain", "Toggle password")}</div>`;
const pair = () =>
  password() +
  password("confirm", "Confirm password") +
  "<small>8+ characters with uppercase and lowercase letters, a number and a symbol.</small>";
act.show = (_, el) => {
  let input = $("input", el.parentElement);
  input.type = input.type === "password" ? "text" : "password";
};
act.account = () =>
  s.me
    ? modal(
        esc(s.me.name),
        `<div class="menu">${s.me.admin ? '<a class="link" href="#admin">Admin dashboard</a>' : ""}<a href="#account">My account</a><a href="#orders">My orders</a><a href="#wishlist">Wishlist</a>${btn("logout", "Sign out", "", "plain")}</div>`,
      )
    : act.login();
act.login = () =>
  modal(
    "Welcome back",
    `<form id="login">${field("email", "Email", "email")}${password()}${btn("forgot", "Forgot password?", "", "link")}<button class="btn">Sign in</button>${btn("register", "Create account", "", "btn alt")}</form>`,
  );
act.register = () =>
  modal(
    "Create account",
    `<form id="register">${field("name", "Full name")}${field("email", "Email", "email")}${pair()}<button class="btn">Register</button>${btn("login", "Back to sign in", "", "link")}</form>`,
  );
act.forgot = () =>
  modal(
    "Reset password",
    `<form id="forgot">${field("email", "Email", "email")}<button class="btn">Send reset link</button></form>`,
  );
forms.forgot = async (b) => {
  await api("auth/forgot-password", "POST", b);
  modal(
    "Check your email",
    "<p>If your account exists and email is configured, you’ll receive a link valid for 20 minutes.</p>",
  );
};
pages.reset = (token) =>
  `<form id="reset" class="panel narrow"><h2>New password</h2><input type="hidden" name="token" value="${esc(token)}">${pair()}<button class="btn">Save password</button></form>`;
forms.reset = async (b) => {
  await api("auth/reset-password", "POST", b);
  await act.logout();
  toast("Password updated. Sign in again.");
};
forms.register = async (b) => {
  await api("auth/register", "POST", b);
  await forms.login(b);
};
forms.login = async (b) => {
  await api("auth/login", "POST", b);
  localStorage.signed = "1";
  s.me = await api("me");
  await merge();
  shell();
  act.close();
  let next = s.after;
  s.after = null;
  toast("Welcome, " + s.me.name);
  if (next) await next();
  else if (s.me.admin) go("admin");
  else await act.route();
};
act.logout = async () => {
  await api("auth/logout", "POST");
  delete localStorage.signed;
  sessionStorage.clear();
  act.clearChat();
  s.me = null;
  s.coupon = "";
  s.after = null;
  s.checkout = null;
  await sync();
  shell();
  act.close();
  go("home");
};
forms.profile = async (b) => {
  await api("me", "PUT", b);
  s.me = await api("me");
  shell();
  toast("Profile updated");
  await act.route();
};
forms.password = async (b) => {
  await api("me/password", "PUT", b);
  await act.logout();
  toast("Sign in with your new password");
};
export function address(a) {
  return [a.name, a.street, a.city, a.state, a.pin, a.phone]
    .map(esc)
    .join(", ");
}
export const addressForm = () =>
  `<form id="address">${field("name", "Full name")}${field("phone", "Mobile number", "tel", "", 'required pattern="[0-9]{10}"')}${field("street", "Street address")}${field("city", "City")}${field("state", "State")}${field("pin", "PIN code", "text", "", 'required pattern="[0-9]{6}"')}<button class="btn">Save address</button></form>`;
act.address = () => modal("New address", addressForm());
forms.address = async (b) => {
  const a = await api("addresses", "POST", b);
  if (s.checkout) s.checkout.addressId = a.id;
  act.close();
  await act.route();
};
act.erase = (path) =>
  confirmAction("Remove this entry?", async () => {
    await api(path, "DELETE");
    await act.route();
  });
act.editReview = (id) =>
  act.review(
    null,
    s.reviews.find((x) => x.id == id),
  );
pages.account = async () => {
  if (!requireLogin(() => act.route()))
    return empty("Sign in to view your account");
  let [addresses, reviews, notes] = await Promise.all(
    ["addresses", "reviews", "notifications"].map((p) => api(p)),
  );
  s.reviews = reviews;
  return `<h1>My account</h1><div class="row"><a class="btn" href="#orders">My orders</a><a class="btn alt" href="#wishlist">Wishlist</a>${btn("logout", "Sign out", "", "link")}</div><div class="split section account"><div class="panel stack"><h2>Personal details</h2><p>${esc(s.me.email)} · Joined ${date(s.me.created_at)}</p><form id="profile">${field("name", "Name", "text", s.me.name)}<button class="btn alt">Save changes</button></form><details><summary>Change password</summary><form id="password">${password("token", "Current password")}${pair()}<button class="btn">Update</button></form></details></div><div class="panel"><h2>Saved addresses</h2>${addresses.map((a) => `<div class="line">${address(a)} ${btn("erase", "Remove", "addresses/" + a.id, "link")}</div>`).join("")}<p>${btn("address", "Add address")}</p></div><div class="panel"><h2>My reviews</h2>${reviews.map((r) => `<div class="line">${esc(r.name)} · ${r.rating}/5<p>${esc(r.body)}</p>${btn("editReview", "Edit", r.id, "link")} ${btn("erase", "Delete", "reviews/" + r.id, "link")}</div>`).join("") || "<p>No reviews yet.</p>"}</div><div class="panel"><h2>Notifications</h2>${notes.map((n) => `<p>${esc(n.message)}</p>`).join("") || "<p>You’re all caught up.</p>"}</div></div>`;
};
