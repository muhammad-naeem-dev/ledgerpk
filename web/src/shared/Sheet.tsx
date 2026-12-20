import { CloseOutlined } from '@ant-design/icons'
import { Button } from 'antd'
import { useEffect, useId, type ReactNode } from 'react'
import { createPortal } from 'react-dom'

type SheetProps = {
  title: string
  /** Leave out while the sheet must stay open, for example while a payment is being sent. */
  onClose?: () => void
  children: ReactNode
}

/** A panel that slides up from the bottom on a phone and shows as a centred dialog on a wider screen. */
export function Sheet({ title, onClose, children }: SheetProps) {
  const titleId = useId()

  useEffect(() => {
    const previousOverflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'   // the page behind the sheet does not scroll
    function closeOnEscape(event: KeyboardEvent) {
      if (event.key === 'Escape') {
        onClose?.()
      }
    }
    window.addEventListener('keydown', closeOnEscape)
    return () => {
      document.body.style.overflow = previousOverflow
      window.removeEventListener('keydown', closeOnEscape)
    }
  }, [onClose])

  return createPortal(
    <div className="sheet-backdrop" onClick={onClose}>
      <div
        className="sheet"
        role="dialog"
        aria-modal="true"
        aria-labelledby={titleId}
        onClick={(event) => event.stopPropagation()}
      >
        <div className="sheet-handle" aria-hidden="true" />
        <div className="sheet-head">
          <h2 id={titleId}>{title}</h2>
          {onClose && <Button type="text" shape="circle" icon={<CloseOutlined />} aria-label="Close" onClick={onClose} />}
        </div>
        {children}
      </div>
    </div>,
    document.body,
  )
}
