# ALALAMY AI backend

This service keeps the OpenAI API key on the server. Never put the key in the Android app, Git history, or a public file.

## Deploy
1. Create a Node.js web service from this repository.
2. Set the service root directory to `backend`.
3. Build command: `npm install`
4. Start command: `npm start`
5. Add private environment variables in the hosting dashboard:
   - `OPENAI_API_KEY`: your server-side API key
   - `OPENAI_MODEL`: optional; defaults to `gpt-5.5`
6. After deployment, verify `https://YOUR-SERVICE/health` returns `{"ok":true,"service":"ALALAMY AI"}`.
7. Set the deployed HTTPS URL in `AIPage.java` as `https://YOUR-SERVICE/api/chat`, then rebuild the APK.

OpenAI API usage is billed separately from ChatGPT subscriptions. Add a usage limit/budget in the API project and keep the key private.
