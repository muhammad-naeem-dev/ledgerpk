import { CopyOutlined, ShareAltOutlined } from '@ant-design/icons'
import { App, Button, Flex } from 'antd'
import type { Me } from '../../api/types'
import { formatPhone } from '../../shared/phone'
import { copyText, shareText } from '../../shared/share'
import { Sheet } from '../../shared/Sheet'

/** To receive money, people need only your mobile number. */
export function ReceiveSheet({ me, onClose }: { me: Me; onClose: () => void }) {
  const { message } = App.useApp()
  const number = formatPhone(me.phone)

  async function copy() {
    if (await copyText(number)) {
      message.success('Number copied')
    }
  }

  async function share() {
    const result = await shareText('My LedgerPK number', `Send me money on LedgerPK: ${number} (${me.fullName})`)
    if (result === 'copied') {
      message.success('Copied, ready to paste')
    }
  }

  return (
    <Sheet title="Receive money" onClose={onClose}>
      <p className="muted" style={{ marginTop: 0 }}>
        Anyone on LedgerPK can send money to your mobile number.
      </p>
      <div className="card center" style={{ padding: '20px 16px', margin: '16px 0 20px' }}>
        <div className="amount" style={{ fontSize: 26, fontWeight: 700, letterSpacing: '0.02em' }}>
          {number}
        </div>
        <div className="muted">{me.fullName}</div>
      </div>
      <Flex gap={8}>
        <Button size="large" block icon={<CopyOutlined />} onClick={copy}>
          Copy
        </Button>
        <Button type="primary" size="large" block icon={<ShareAltOutlined />} onClick={share}>
          Share
        </Button>
      </Flex>
    </Sheet>
  )
}
