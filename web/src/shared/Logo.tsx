/** The LedgerPK mark: an "L" drawn like a ledger page with two entries. Same drawing as public/favicon.svg. */
export function LogoMark({ size = 32 }: { size?: number }) {
  return (
    <svg width={size} height={size} viewBox="0 0 64 64" aria-hidden="true">
      <rect width="64" height="64" rx="16" fill="#0E7490" />
      <LedgerStrokes />
    </svg>
  )
}

/** Only the white strokes, used large and faint on the balance card. */
export function LedgerLines({ className }: { className?: string }) {
  return (
    <svg className={className} viewBox="0 0 64 64" aria-hidden="true">
      <LedgerStrokes />
    </svg>
  )
}

function LedgerStrokes() {
  return (
    <>
      <path d="M21 17v30h22" fill="none" stroke="#fff" strokeWidth="7" strokeLinecap="round" strokeLinejoin="round" />
      <path d="M31 24h12M31 34h7" fill="none" stroke="#fff" strokeOpacity=".72" strokeWidth="5" strokeLinecap="round" />
    </>
  )
}
