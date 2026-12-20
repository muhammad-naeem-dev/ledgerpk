import type { ThemeConfig } from 'antd'

/** Ant Design with one brand colour, larger touch targets and the system font. Colours match global.css. */
export const ledgerTheme: ThemeConfig = {
  token: {
    colorPrimary: '#0E7490',
    colorSuccess: '#15803D',
    colorLink: '#0E7490',
    colorLinkHover: '#155E75',
    colorLinkActive: '#164E63',
    colorBgLayout: '#F3F5F7',
    borderRadius: 10,
    borderRadiusLG: 14,
    fontFamily: "system-ui, -apple-system, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif",
  },
  components: {
    Button: { controlHeightLG: 48, fontWeight: 600 },
    Input: { controlHeightLG: 48 },
    Segmented: { itemSelectedColor: '#0E7490' },
  },
}
