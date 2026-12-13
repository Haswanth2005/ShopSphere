# HTML, CSS and JavaScript project write-up

I built the ShopSphere interface with semantic HTML5, CSS and vanilla JavaScript modules. The document uses a header, navigation, a main region, forms, dialogs and a footer. Shared rendering functions produce product cards, form fields, price summaries and navigation controls. This kept the storefront and customer account screens visually consistent without requiring a frontend framework.

I used CSS custom properties for the colour palette, font weights and borders. Grid controls product listings and dashboard panels, while Flexbox aligns the search field, buttons and order totals. Media queries change the desktop catalogue into a two-column mobile layout and move filters into a disclosure panel. I used locally bundled typography, original product imagery and Lucide icons. Visible focus indicators, labelled inputs and reduced-motion styles support keyboard and motion-sensitive users.

JavaScript listens for form submissions, navigation changes and button actions. A shared Fetch client sends JSON to the Spring REST APIs and handles session renewal. Product search requests suggestions as the customer types. Filter changes update the URL and request a new database page. The cart drawer displays the server’s quote so that the browser does not determine the amount charged.

I used HTML constraints for required fields, phone numbers and postal codes, then checked password confirmation in JavaScript. Server validation provides another layer. The admin interface renders database reports with Chart.js.

I verified the homepage at four viewport widths in Chrome. Browser automation registered a customer, searched the catalogue, applied a coupon, completed simulated checkout and confirmed that an administrator’s status update appeared in the customer’s order history.
