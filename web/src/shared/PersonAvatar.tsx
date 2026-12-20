import { LogoMark } from './Logo'

// Muted colours that all keep white initials readable (contrast above 4.5:1).
const COLOURS = ['#0E7490', '#4338CA', '#9A3412', '#9D174D', '#166534', '#475569']

function colourFor(name: string): string {
  let hash = 0
  for (const char of name) {
    hash = (hash * 31 + char.charCodeAt(0)) | 0
  }
  return COLOURS[Math.abs(hash) % COLOURS.length]
}

function initials(name: string): string {
  const parts = name.trim().split(/\s+/)
  return ((parts[0]?.[0] ?? '') + (parts.length > 1 ? parts[parts.length - 1][0] : '')).toUpperCase()
}

/** Initials in a circle, the same colour every time for the same name. LedgerPK itself shows its mark. */
export function PersonAvatar({ name, size = 40, system = false }: { name: string; size?: number; system?: boolean }) {
  if (system) {
    return <LogoMark size={size} />
  }
  return (
    <span className="avatar" style={{ width: size, height: size, fontSize: size * 0.36, background: colourFor(name) }} aria-hidden="true">
      {initials(name)}
    </span>
  )
}
