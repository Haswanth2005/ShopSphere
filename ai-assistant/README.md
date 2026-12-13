# Shopping assistant

The browser module is [assistant.js](../frontend/js/assistant.js). The [Spring endpoint](../backend/src/main/java/in/shopsphere/controller/Assistant.java) accepts up to 400 characters plus four previous result IDs. Chat text stays in page memory and clears on logout or reload.

The default mode needs no key. It extracts a rupee budget, scores title, category, brand and specification terms against up to 500 available products, then returns up to four current database rows. Try “smartphones under ₹20,000”, “laptop for programming”, “gaming headphones” and “compare these two”. Comparison reuses the first two previous IDs and retrieves their current data. Returns and delivery use local policy text. Order status always uses the current principal and bypasses the model.

To enable retrieval-augmented generation set ASSISTANT_ENDPOINT to an HTTPS chat-completions endpoint, ASSISTANT_MODEL to its model identifier and ASSISTANT_KEY in the backend environment. The adapter sends the product question, policy and public result rows and reads choices[0].message.content. It falls back to local results on request failure. The database supplies product cards even when a model responds. Model text can be inaccurate. Review provider privacy terms before enabling. Avoid personal information in queries. No provider was contacted during verification.
