/**
 * Copies text. The Clipboard API works only on https or localhost, so on a phone opening the dev server
 * over Wi-Fi (plain http) the older copy command is used instead.
 */
export async function copyText(text: string): Promise<boolean> {
  if (navigator.clipboard && window.isSecureContext) {
    await navigator.clipboard.writeText(text)
    return true
  }
  const area = document.createElement('textarea')
  area.value = text
  area.setAttribute('readonly', '')
  area.style.position = 'fixed'
  area.style.opacity = '0'
  document.body.appendChild(area)
  area.select()
  const copied = document.execCommand('copy')
  area.remove()
  return copied
}

/**
 * Opens the phone's share sheet when the browser has one (most phones do, on https); otherwise copies the text.
 * Returns what happened, so the caller can say "Copied".
 */
export async function shareText(title: string, text: string): Promise<'shared' | 'copied' | 'cancelled' | 'failed'> {
  if (navigator.share) {
    try {
      await navigator.share({ title, text })
      return 'shared'
    } catch {
      return 'cancelled'   // the user closed the share sheet
    }
  }
  return (await copyText(text)) ? 'copied' : 'failed'
}
