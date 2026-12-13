# ALALAMY AI backend (Google Gemini)

This service connects the Android app to Google Gemini. The Gemini API key stays on the server. Never put it in the Android app, Git history, or a public file.

## Deploy
1. Deploy this repository as a Node.js web service.
2. Set the service root directory to `backend`.
3. Build command: `npm install`
4. Start command: `npm start`
5. Add these as private environment variables in the hosting dashboard:
   - `GEMINI_API_KEY`: the API key created by the account owner in Google AI Studio
   - `GEMINI_MODEL`: optional; defaults to `gemini-2.5-flash`
6. After deployment, verify `https://YOUR-SERVICE/health` returns JSON with `"ok":true` and `"provider":"Gemini"`.
7. Set the deployed HTTPS URL in `AIPage.java` as `https://YOUR-SERVICE/api/chat`, then rebuild the APK.

Create and manage the key only through the official Google AI Studio account. An adult account owner should review applicable terms, quotas, and any billing settings. Never share the key in chat or commit it to GitHub.
