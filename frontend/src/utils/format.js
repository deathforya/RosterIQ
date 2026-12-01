export const TODAY = new Date()
export const CURRENT_YEAR = TODAY.getFullYear()
export const CURRENT_MONTH = TODAY.getMonth() + 1

export function label(value) {
  return String(value ?? '')
    .toLowerCase()
    .replaceAll('_', ' ')
    .replace(/^./, (character) => character.toUpperCase())
}

export function period(roster) {
  if (!roster) return '—'
  return new Date(roster.year, (roster.month || 1) - 1).toLocaleDateString(undefined, {
    month: 'long',
    year: 'numeric',
  })
}

export function todayIso(date = new Date()) {
  return [date.getFullYear(), String(date.getMonth() + 1).padStart(2, '0'), String(date.getDate()).padStart(2, '0')].join('-')
}

export function initials(value) {
  return String(value || '?')
    .split(' ')
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0].toUpperCase())
    .join('')
}
