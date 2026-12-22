// Guides, in the order the guides index and the "Related" lists show them.
export interface Guide {
  href: string;
  title: string;
  summary: string;
}

export const GUIDES: Guide[] = [
  {
    href: "/guides/save-whatsapp-status",
    title: "How to save a WhatsApp status on Android",
    summary: "Four ways to keep a photo or video status: ask for it, screenshot it, copy the file, or use a status saver.",
  },
  {
    href: "/guides/whatsapp-status-folder",
    title: "Where WhatsApp statuses are stored on Android",
    summary: "The exact .Statuses folder path for WhatsApp and WhatsApp Business, and what to do when you can't see it.",
  },
  {
    href: "/guides/long-video-whatsapp-status",
    title: "How to post a long video on WhatsApp Status",
    summary: "Cut one long video into numbered clips that fit a status and post in the right order.",
  },
  {
    href: "/guides/status-saver-not-working",
    title: "Status saver not working? Fixes that help",
    summary: "An empty list, a folder that won't connect, saves you can't find. What causes each one and how to fix it.",
  },
  {
    href: "/guides/does-whatsapp-notify-saved-status",
    title: "Does WhatsApp tell someone you saved their status?",
    summary: "What the person who posted can see, what they can't, and what is fair to do with a status you keep.",
  },
  {
    href: "/guides/save-whatsapp-business-status",
    title: "How to save WhatsApp Business statuses",
    summary: "Business keeps its statuses in a different folder. How to save them, also with two WhatsApp apps on one phone.",
  },
];
