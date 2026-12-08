import { DEFAULT_STATE } from '../../lib/indiaLocations'
import type { AddressType } from './types'

export interface AddressForm {
  addressType: AddressType
  line1: string
  line2: string
  landmark: string
  city: string
  state: string
  pinCode: string
}

export const EMPTY_ADDRESS: AddressForm = {
  addressType: 'HOME',
  line1: '',
  line2: '',
  landmark: '',
  city: '',
  state: DEFAULT_STATE,
  pinCode: '',
}
