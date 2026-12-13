import { $$, state as s, act, pages, api, toast, empty } from "./api.js";
import { grid } from "./products.js";
import { sync } from "./cart.js";
act.wish = async (id) => {
  let exists = s.wish.some((p) => p.id == id);
  if (s.me)
    await api(
      "wishlist/items" + (exists ? "/" + id : ""),
      exists ? "DELETE" : "POST",
      exists ? undefined : { productId: +id },
    );
  else
    localStorage.wish = JSON.stringify(
      exists
        ? s.wish.filter((p) => p.id != id)
        : [await api("products/" + id), ...s.wish],
    );
  await sync();
  $$(".fav")
    .filter((x) => x.dataset.id == id)
    .forEach((x) => x.classList.toggle("saved", !exists));
  if (location.hash === "#wishlist") await act.route();
  toast(exists ? "Removed from wishlist" : "Saved to wishlist");
};
pages.wishlist = async () => {
  if (!s.me)
    s.wish = (
      await Promise.all(
        s.wish.map((x) => api("products/" + x.id).catch(() => null)),
      )
    ).filter(Boolean);
  return (
    "<h1>Wishlist</h1>" +
    (s.wish.length ? grid(s.wish) : empty("Save your favourites here"))
  );
};
