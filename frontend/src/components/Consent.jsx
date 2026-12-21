import { Link } from 'react-router-dom'

export default function Consent({ value, onChange, health = true }) {
  const set = (k) => (e) => onChange({ ...value, [k]: e.target.checked })
  return (
    <fieldset className="consent">
      <label><input type="checkbox" checked={value.confirmAdult} onChange={set('confirmAdult')} /> I am 18 or older.</label>
      <label>
        <input type="checkbox" checked={value.acceptTerms} onChange={set('acceptTerms')} /> I agree to the{' '}
        <Link to="/terms" target="_blank">Terms of Service</Link> and <Link to="/privacy" target="_blank">Privacy Policy</Link>.
      </label>
      {health && (
        <label>
          <input type="checkbox" checked={value.consentHealthData} onChange={set('consentHealthData')} /> I consent to MindEase
          processing my wellbeing and health information, including automated analysis, to give me suggestions and connect me
          with therapists. I can withdraw this any time.
        </label>
      )}
    </fieldset>
  )
}

export const emptyConsent = { acceptTerms: false, confirmAdult: false, consentHealthData: false }
