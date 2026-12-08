/**
 * Makes the browser of the tests report the languages given, as navigator.languages does. jsdom
 * reports en-US; most tests use a browser in Portuguese.
 */
export function setBrowserLanguages(languages: string[]): void {
  Object.defineProperty(window.navigator, 'languages', { value: languages, configurable: true })
}
