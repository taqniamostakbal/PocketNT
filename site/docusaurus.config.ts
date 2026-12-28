import {themes as prismThemes} from 'prism-react-renderer';
import type {Config} from '@docusaurus/types';
import type * as Preset from '@docusaurus/preset-classic';
import repoLinks from './plugins/repo-links';
import software from './plugins/software';

const github = 'https://github.com/everettjf/PocketNT';

const config: Config = {
  title: 'PocketNT',
  tagline: 'Windows programs on Android, without a virtual machine',
  favicon: 'icon.svg',
  url: 'https://pocketnt.com',
  baseUrl: '/',
  trailingSlash: false,
  future: {v4: true},
  onBrokenLinks: 'throw',
  onBrokenAnchors: 'throw',
  // The documents are plain Markdown, so that GitHub shows them as well.
  markdown: {format: 'detect', hooks: {onBrokenMarkdownLinks: 'throw', onBrokenMarkdownImages: 'throw'}},
  i18n: {defaultLocale: 'en', locales: ['en']},
  headTags: [{tagName: 'link', attributes: {rel: 'apple-touch-icon', href: '/icon-180.png'}}],

  presets: [
    [
      'classic',
      {
        docs: {
          path: '../docs',
          sidebarPath: './sidebars.ts',
          editUrl: ({docPath}) => `${github}/edit/main/docs/${docPath}`,
          beforeDefaultRemarkPlugins: [repoLinks],
        },
        blog: {
          blogTitle: 'The PocketNT blog',
          blogDescription: 'What is new in PocketNT, and how it works inside.',
          blogSidebarTitle: 'All posts',
          blogSidebarCount: 'ALL',
          feedOptions: {type: ['rss', 'atom'], title: 'PocketNT', xslt: true},
          onInlineTags: 'throw',
          onInlineAuthors: 'throw',
          onUntruncatedBlogPosts: 'throw',
        },
        theme: {customCss: './src/css/custom.css'},
      } satisfies Preset.Options,
    ],
  ],

  plugins: [software],

  themeConfig: {
    image: 'images/cover.jpg',
    metadata: [{name: 'twitter:card', content: 'summary_large_image'}],
    colorMode: {respectPrefersColorScheme: true},
    navbar: {
      title: 'PocketNT',
      logo: {alt: '', src: 'icon.svg', width: 32, height: 32},
      items: [
        {type: 'docSidebar', sidebarId: 'docs', label: 'Documents', position: 'left'},
        {to: '/software', label: 'Software', position: 'left'},
        {to: '/blog', label: 'Blog', position: 'left'},
        {href: `${github}/releases/latest`, label: 'Download', position: 'right'},
        {href: github, label: 'GitHub', position: 'right'},
      ],
    },
    footer: {
      links: [
        {
          title: 'Documents',
          items: [
            {label: 'Install', to: '/docs/install'},
            {label: 'Software that runs', to: '/software'},
            {label: 'How to install programs', to: '/docs/programs'},
            {label: 'Architecture', to: '/docs/architecture'},
            {label: 'Roadmap and known limits', to: '/docs/roadmap'},
          ],
        },
        {
          title: 'Talk to us',
          items: [
            {label: 'Discord', href: 'https://discord.gg/GJquA7AbEs'},
            {label: 'Telegram', href: 'https://t.me/pocketnt'},
            {label: 'Report a problem', href: `${github}/issues`},
          ],
        },
        {
          title: 'PocketNT',
          items: [
            {label: 'Blog', to: '/blog'},
            {label: 'Source', href: github},
            {label: 'License: GPL-3.0', href: `${github}/blob/main/LICENSE`},
          ],
        },
      ],
      copyright: `
        <p>Thanks to <a href="https://github.com/tiann/iDroid">iDroid</a>, which runs iOS on Android and gave us the idea for PocketNT. The code here is our own, without Microsoft code.</p>
        <p>PocketNT is an independent project, not affiliated with or endorsed by Microsoft or Google. Windows is a trademark of Microsoft, Android of Google.</p>
        <p>The Android robot in the icon is reproduced or modified from work created and shared by Google and used according to terms described in the <a href="https://creativecommons.org/licenses/by/3.0/">Creative Commons 3.0 Attribution License</a>.</p>`,
    },
    prism: {theme: prismThemes.github, darkTheme: prismThemes.vsDark, additionalLanguages: ['bash']},
  } satisfies Preset.ThemeConfig,
};

export default config;
