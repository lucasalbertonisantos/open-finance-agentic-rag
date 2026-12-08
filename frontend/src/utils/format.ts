/** Formats an ISO date (2026-12-01) or date-time as 01/12/2026, without time zone shifts. */
export function formatDate(iso: string): string {
  const [year, month, day] = iso.slice(0, 10).split('-')
  return `${day}/${month}/${year}`
}

/** Joins the lines of a text taken from a PDF, which keeps the line breaks of the page. */
export function joinLines(text: string): string {
  return text
    .split('\n')
    .map((line) => line.trim())
    .filter((line) => line.length > 0)
    .join(' ')
}

/** Formats a number with the separators of Brazil: 12345 becomes 12.345. */
export function formatNumber(value: number): string {
  return value.toLocaleString('pt-BR')
}
