/** Kind of an indexed document, which groups them on the home page. */
export type DocumentGroup = 'regulation' | 'manual' | 'api'

/** A document the assistant answers from. */
export interface IndexedDocument {
  /** Code of the document in the backend (table document, migration V3). */
  code: string
  /** Official name, the same in every language. */
  name: string
  /** Official page of the document, for people (not the download address). */
  url: string
  group: DocumentGroup
}

const BCB = 'https://www.bcb.gov.br/estabilidadefinanceira/exibenormativo'
const OPEN_FINANCE = 'https://github.com/OpenBanking-Brasil'

/**
 * The documents indexed today, as in backend/src/main/resources/db/migration/V3__insert_documents.sql.
 * Adding a document to the backend takes a migration and a processor, so this list changes in the
 * same commit. The versions are not listed: the backend downloads new ones by itself, and each
 * cited source shows the version used.
 */
export const DOCUMENTS: IndexedDocument[] = [
  {
    code: 'RES_CONJ_1',
    name: 'Resolução Conjunta nº 1/2020',
    url: `${BCB}?tipo=Resolu%C3%A7%C3%A3o%20Conjunta&numero=1`,
    group: 'regulation',
  },
  { code: 'CIRC_4015', name: 'Circular nº 4.015/2020', url: `${BCB}?tipo=Circular&numero=4015`, group: 'regulation' },
  {
    code: 'RES_BCB_32',
    name: 'Resolução BCB nº 32/2020',
    url: `${BCB}?tipo=Resolu%C3%A7%C3%A3o%20BCB&numero=32`,
    group: 'regulation',
  },
  {
    code: 'MANUAL_APIS',
    name: 'Manual de APIs do Open Finance (IN BCB nº 615/2025)',
    url: `${BCB}?tipo=Instru%C3%A7%C3%A3o%20Normativa%20BCB&numero=615`,
    group: 'manual',
  },
  {
    code: 'MANUAL_SECURITY',
    name: 'Manual de Segurança do Open Finance (IN BCB nº 720/2026)',
    url: `${BCB}?tipo=Instru%C3%A7%C3%A3o%20Normativa%20BCB&numero=720`,
    group: 'manual',
  },
  {
    code: 'MANUAL_SCOPE',
    name: 'Manual de Escopo de Dados e Serviços do Open Finance (IN BCB nº 759/2026)',
    url: `${BCB}?tipo=Instru%C3%A7%C3%A3o%20Normativa%20BCB&numero=759`,
    group: 'manual',
  },
  {
    code: 'MANUAL_CX',
    name: 'Manual de Experiência do Cliente no Open Finance (IN BCB nº 760/2026)',
    url: `${BCB}?tipo=Instru%C3%A7%C3%A3o%20Normativa%20BCB&numero=760`,
    group: 'manual',
  },
  {
    code: 'API_CONSENTS',
    name: 'API Consents - Open Finance Brasil',
    url: `${OPEN_FINANCE}/api-consents`,
    group: 'api',
  },
  {
    code: 'API_ACCOUNTS',
    name: 'API Accounts - Open Finance Brasil',
    url: `${OPEN_FINANCE}/api-accounts`,
    group: 'api',
  },
  {
    code: 'API_RESOURCES',
    name: 'API Resources - Open Finance Brasil',
    url: `${OPEN_FINANCE}/openapi/tree/main/swagger-apis/resources`,
    group: 'api',
  },
]
