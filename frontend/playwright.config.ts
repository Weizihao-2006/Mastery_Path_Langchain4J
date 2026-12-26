import { defineConfig } from '@playwright/test'

const url = process.env.DESK_URL || 'http://127.0.0.1:5176'
export default defineConfig({
  testDir: './e2e',
  use: {
    baseURL: url,
    channel: process.env.CHROME_CHANNEL,
    viewport: { width: 1440, height: 900 },
  },
  webServer: process.env.DESK_URL ? undefined : {
    command: 'npm run dev -- --host 127.0.0.1 --port 5176 --strictPort',
    url,
  },
})
