// Links and facts used across the site. Keep the store id in sync with applicationId in app/build.gradle.
export const SITE = "https://lumen.dculus.com";
export const PLAY = "https://play.google.com/store/apps/details?id=com.softwares.bannari.whatstouch";
export const SOURCE = "https://github.com/dculussoftwares/lumen";
export const ISSUES = `${SOURCE}/issues`;
export const VESPER = "https://vesper.dculus.com";
export const MAKER = { name: "Dculus", url: "https://dculus.com", github: "https://github.com/dculussoftwares" };
/** The person who makes Lumen. Google Play shows the longer form of the name as the developer. */
export const AUTHOR = { name: "Natheesh", playName: "Natheeshkumar" };
export const CONTACT_EMAIL = "support@dculus.com";
// minSdk 24 (app/build.gradle).
export const MIN_ANDROID = "Android 7.0";

/**
 * A Play link that tells Play where the install came from. Play Console > Acquisition reports utm_source and
 * utm_campaign, so the button's position goes in utm_campaign.
 */
export function playLink(position: string): string {
  const referrer = `utm_source=lumen.dculus.com&utm_medium=website&utm_campaign=${position}&utm_content=${position}`;
  return `${PLAY}&referrer=${encodeURIComponent(referrer)}`;
}

// Website statistics (components/Analytics.astro). Both ids are public: they ship to every browser and can only send
// events. Both run on ANALYTICS_HOST only, so local builds are not counted.
export const ANALYTICS_HOST = "lumen.dculus.com";
/** Self-hosted OpenPanel, project `lumen`. Served first-party from lumen.dculus.com/_e by a Worker in dculus-infra. */
export const OPENPANEL_CLIENT_ID = "7a449c71-8e5d-4c65-9553-6d718ddcfb0c";
export const OPENPANEL_API_URL = "/_e";
/** Google Analytics 4: web stream "Lumen website" in the property lumen-status-saver, which the app reports to too. */
export const GA_MEASUREMENT_ID = "G-43N2HJ52NQ";

export interface Faq {
  q: string;
  a: string;
}

export interface Credit {
  title: string;
  page: string;
  author?: string;
  licence: string;
  licenceUrl: string;
  source: string;
}

/** The photographs used as sample statuses in the app screens (public/photos), cropped square. */
export const PHOTO_CREDITS: Credit[] = [
  { title: "Diwali Decorations Kolam Rangoli", page: "https://commons.wikimedia.org/w/index.php?curid=29674960", author: "Subharnab Majumdar", licence: "CC BY 2.0", licenceUrl: "https://creativecommons.org/licenses/by/2.0/", source: "Wikimedia Commons" },
  { title: "Golden Retriever Puppy", page: "https://commons.wikimedia.org/w/index.php?curid=44518979", author: "Johannnes89", licence: "CC BY-SA 4.0", licenceUrl: "https://creativecommons.org/licenses/by-sa/4.0/", source: "Wikimedia Commons" },
  { title: "Filter Kaapi at Sarvana Bhavan", page: "https://commons.wikimedia.org/w/index.php?curid=103231422", author: "Sharvarism", licence: "CC BY-SA 4.0", licenceUrl: "https://creativecommons.org/licenses/by-sa/4.0/", source: "Wikimedia Commons" },
  { title: "Sunset- Waves", page: "https://commons.wikimedia.org/w/index.php?curid=6800597", author: "Fearisstrong", licence: "CC BY-SA 3.0", licenceUrl: "https://creativecommons.org/licenses/by-sa/3.0/", source: "Wikimedia Commons" },
  { title: "Birthday Cake Candles", page: "https://www.rawpixel.com/image/5969531/birthday-cake-candles", licence: "CC0", licenceUrl: "https://creativecommons.org/publicdomain/zero/1.0/", source: "rawpixel" },
  { title: "Beautiful fireworks night sky", page: "https://www.rawpixel.com/image/6038039/photo-image-lights-public-domain-celebration", licence: "CC0", licenceUrl: "https://creativecommons.org/publicdomain/zero/1.0/", source: "rawpixel" },
];
