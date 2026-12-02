package com.openfinance.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import com.openfinance.assistant.model.Chunk;
import com.openfinance.assistant.utils.extractor.OpenApiReaderUtils;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link OpenApiChunkerService}, with a small specification that has the same
 * structure as the real ones.
 */
class OpenApiChunkerServiceTest {

	private static final String DOCUMENT = "Sample API";

	private static final String SPECIFICATION = """
			openapi: 3.0.0
			info:
			  title: API Sample
			  version: 1.0.0
			  description: |
			    Texto inicial.
			    # Orientações
			    Regras gerais.
			    ## Permissions
			    ### `/accounts`
			    - ACCOUNTS_READ
			servers:
			  - url: https://api.example.org
			    description: Produção
			tags:
			  - name: Accounts
			    description: Contas do cliente
			paths:
			  /accounts/{accountId}:
			    get:
			      summary: Obtém a conta.
			      description: Retorna os dados da conta.
			      operationId: getAccount
			      security:
			        - OAuth2Security:
			            - accounts
			      parameters:
			        - $ref: '#/components/parameters/accountId'
			      responses:
			        '200':
			          $ref: '#/components/responses/OK'
			        '529':
			          description: Site sobrecarregado
			          content:
			            application/json:
			              schema:
			                type: object
			                properties:
			                  code:
			                    type: string
			                    description: Código do erro
			components:
			  parameters:
			    accountId:
			      name: accountId
			      in: path
			      required: true
			      description: Identificador da conta
			  responses:
			    OK:
			      description: Dados da conta
			      content:
			        application/json:
			          schema:
			            $ref: '#/components/schemas/Account'
			  schemas:
			    Account:
			      description: Conta do cliente
			      type: object
			      required:
			        - type
			      properties:
			        type:
			          type: string
			          description: Tipo da conta
			          enum:
			            - CONTA_CORRENTE
			            - POUPANCA
			        limits:
			          type: array
			          items:
			            $ref: '#/components/schemas/Limit'
			        owner:
			          type: object
			          description: Titular
			          properties:
			            name:
			              type: string
			              description: Nome do titular
			    Limit:
			      allOf:
			        - $ref: '#/components/schemas/Account'
			        - type: object
			          properties:
			            amount:
			              type: number
			              description: Valor do limite
			  securitySchemes:
			    OAuth2Security:
			      type: oauth2
			      description: Fluxo OAuth
			      flows:
			        authorizationCode:
			          scopes:
			            accounts: Leitura de contas
			""";

	private final OpenApiChunkerService chunker = new OpenApiChunkerService(new OpenApiReaderUtils());

	/**
	 * Checks the chunks of each part of the specification, in order.
	 */
	@Test
	void createsTheChunksInOrder() {
		List<Chunk> chunks = chunker.chunk(DOCUMENT, SPECIFICATION);

		assertThat(chunks).extracting(Chunk::section)
			.containsExactly("Overview", "Overview: Orientações", "Overview: Orientações > Permissions > `/accounts`",
					"GET /accounts/{accountId}", "Schema: Account", "Schema: Limit", "Security schemes");
		assertThat(chunks).extracting(Chunk::document).containsOnly(DOCUMENT);
	}

	/**
	 * Checks that the first overview chunk has the title, version, servers and tags, and that
	 * each section keeps the titles of its parent headings.
	 */
	@Test
	void describesTheOverview() {
		List<Chunk> chunks = chunker.chunk(DOCUMENT, SPECIFICATION);

		assertThat(chunks.get(0).text()).isEqualTo(
				"API Sample 1.0.0\nServer: https://api.example.org - Produção\nTag: Accounts - Contas do cliente\nTexto inicial.");
		assertThat(chunks.get(2).text()).isEqualTo("Orientações\nPermissions\n`/accounts`\n- ACCOUNTS_READ");
	}

	/**
	 * Checks that an operation is described with its references resolved.
	 */
	@Test
	void describesAnOperationWithItsReferencesResolved() {
		Chunk operation = chunker.chunk(DOCUMENT, SPECIFICATION).get(3);

		assertThat(operation.text()).isEqualTo("""
				GET /accounts/{accountId}
				Summary: Obtém a conta.
				Description: Retorna os dados da conta.
				Operation ID: getAccount
				Security: OAuth2Security (scopes: accounts)
				Parameters:
				- accountId (path, required): Identificador da conta
				Responses:
				- 200: Dados da conta (schema Account)
				- 529: Site sobrecarregado (schema object)
				  Type: object
				  Properties:
				    - code (string): Código do erro""");
	}

	/**
	 * Checks that a schema is described with its required fields, allowed values, references
	 * and inline objects.
	 */
	@Test
	void describesASchema() {
		Chunk schema = chunker.chunk(DOCUMENT, SPECIFICATION).get(4);

		assertThat(schema.text()).isEqualTo("""
				Schema: Account
				Description: Conta do cliente
				Type: object
				Required: type
				Properties:
				  - type (string): Tipo da conta; values: CONTA_CORRENTE, POUPANCA
				  - limits (array of Limit)
				  - owner (object): Titular
				    Type: object
				    Properties:
				      - name (string): Nome do titular""");
	}

	/**
	 * Checks that the members of a composition are listed, inline ones with their fields.
	 */
	@Test
	void describesACompositionOfSchemas() {
		Chunk schema = chunker.chunk(DOCUMENT, SPECIFICATION).get(5);

		assertThat(schema.text()).isEqualTo("""
				Schema: Limit
				allOf:
				- Account
				- inline schema
				  Type: object
				  Properties:
				    - amount (number): Valor do limite""");
	}

	/**
	 * Checks that the security schemes are described with their flows and scopes.
	 */
	@Test
	void describesTheSecuritySchemes() {
		Chunk security = chunker.chunk(DOCUMENT, SPECIFICATION).getLast();

		assertThat(security.text()).isEqualTo("""
				Security schemes
				- OAuth2Security (oauth2): Fluxo OAuth
				  Flow authorizationCode:
				    Scope accounts: Leitura de contas""");
	}

}
