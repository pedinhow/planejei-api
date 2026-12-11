package br.edu.ufersa.planejei;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Valida a carga oficial da BNCC (V10, complementada pela V13) no banco de teste.
 *
 * <p>As contagens são exatas porque a carga é a única origem dos registros com
 * a etapa "Ensino Fundamental"; os testes que criam dados usam etapas
 * próprias e rodam em transação com rollback.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class BnccCargaTest {

	private static final String ETAPA = "Ensino Fundamental";

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private MockMvc mockMvc;

	@Test
	void deveCarregarVolumeOficialDaBncc() {
		// V10+V13: 391 LP + 104 Computação; V16 acrescenta 913 habilidades dos
		// outros componentes do Ensino Fundamental (1.304 no total).
		assertThat(contar("""
				select count(*) from habilidade
				where etapa = ? and tipo = 'DISCIPLINA'
				""", ETAPA)).isEqualTo(1304);
		assertThat(contar("""
				select count(*) from habilidade
				where etapa = ? and tipo = 'COMPUTACAO'
				""", ETAPA)).isEqualTo(104);
		// V10+V13: 218 objetos; V16 acrescenta 616 objetos de outros componentes.
		assertThat(contar("""
				select count(*) from objeto_conhecimento where etapa = ?
				""", ETAPA)).isEqualTo(834);
		// V10: 529 vínculos; V16 acrescenta 1.350 vínculos dos novos componentes.
		assertThat(contar("""
				select count(*) from habilidade_objeto_conhecimento vinculo
				join habilidade h on h.id = vinculo.habilidade_id
				where h.etapa = ?
				""", ETAPA)).isEqualTo(1879);
	}

	@Test
	void deveCarregarEducacaoInfantilSemEnsinoMedio() {
		// Os 11 objetivos de Computação da EI são representados como habilidades
		// com etapa "Educação Infantil" e ano nulo.
		assertThat(contar("""
				select count(*) from habilidade
				where etapa = 'Educação Infantil' and tipo = 'COMPUTACAO'
				""")).isEqualTo(11);
		assertThat(contar("""
				select count(*) from habilidade
				where etapa = 'Educação Infantil' and ano_inicial is null and ano_final is null
				""")).isEqualTo(11);
		assertThat(contar("select count(*) from habilidade where codigo like 'EM%'"))
				.isZero();
	}

	@Test
	void deveManterTodosOsComponentesDoEfSelecionaveis() {
		// V16 semeou apenas Português como selecionável; V19 ativou os nove
		// componentes do EF após a validação de etapa/ano/disciplina.
		assertThat(contar("select count(*) from disciplina where selecionavel = true"))
				.isEqualTo(9);
		assertThat(contar("select count(*) from disciplina")).isEqualTo(9);
		assertThat(contar("select count(*) from disciplina where selecionavel = false"))
				.isZero();
	}

	@Test
	void devePreservarHierarquiaDosObjetosDeComputacao() {
		assertThat(contar("""
				select count(*) from objeto_conhecimento
				where tipo = 'COMPUTACAO' and pai_id is not null
				""")).isEqualTo(30);
		assertThat(contar("""
				select count(*) from objeto_conhecimento
				where tipo = 'COMPUTACAO' and pai_id is null
				""")).isEqualTo(29);
	}

	@Test
	void deveCarregarObjetosDeComputacaoComEixo() {
		assertThat(contar("""
				select count(*) from objeto_conhecimento
				where etapa = ? and tipo = 'COMPUTACAO'
				""", ETAPA)).isEqualTo(59);
		assertThat(contar("""
				select count(*) from objeto_conhecimento
				where etapa = ? and tipo = 'COMPUTACAO' and eixo is null
				""", ETAPA)).isZero();
		assertThat(contar("""
				select count(*) from objeto_conhecimento
				where etapa = ? and tipo = 'COMPUTACAO'
				  and eixo = 'Pensamento Computacional'
				""", ETAPA)).isEqualTo(27);
		assertThat(contar("""
				select count(*) from objeto_conhecimento
				where etapa = ? and tipo = 'COMPUTACAO'
				  and eixo = 'Mundo Digital'
				""", ETAPA)).isEqualTo(17);
		assertThat(contar("""
				select count(*) from objeto_conhecimento
				where etapa = ? and tipo = 'COMPUTACAO'
				  and eixo = 'Cultura Digital'
				""", ETAPA)).isEqualTo(15);
	}

	@Test
	void deveCarregarOsQuatroObjetosAgrupadoresSemVinculoInventado() {
		assertThat(contar("""
				select count(*) from objeto_conhecimento
				where etapa = ? and tipo = 'COMPUTACAO'
				  and nome in ('Programação', 'Estratégias de solução de problemas',
				               'Armazenamento e Transmissão de dados',
				               'Sistemas distribuídos e internet')
				""", ETAPA)).isEqualTo(4);
		assertThat(contar("""
				select count(*) from habilidade_objeto_conhecimento vinculo
				join objeto_conhecimento objeto on objeto.id = vinculo.objeto_conhecimento_id
				where objeto.etapa = ? and objeto.tipo = 'COMPUTACAO'
				  and objeto.nome in ('Programação', 'Estratégias de solução de problemas',
				                      'Armazenamento e Transmissão de dados',
				                      'Sistemas distribuídos e internet')
				""", ETAPA)).isZero();
	}

	@Test
	void devePreencherAnoDeTodasAsHabilidadesDaCarga() {
		assertThat(contar("""
				select count(*) from habilidade
				where etapa = ? and (ano_inicial is null or ano_final is null)
				""", ETAPA)).isZero();
		assertThat(contar("""
				select count(*) from habilidade
				where etapa = ? and ano_final < ano_inicial
				""", ETAPA)).isZero();
	}

	@Test
	void devePreencherCampoEPraticaApenasEmLinguaPortuguesa() {
		// Somente as 391 habilidades de Português recebem campo de atuação e
		// prática de linguagem; os 913 componentes restantes não têm esses campos.
		assertThat(contar("""
				select count(*) from habilidade
				where etapa = ? and tipo = 'DISCIPLINA'
				  and campo_atuacao is null and pratica_linguagem is null
				""", ETAPA)).isEqualTo(913);
		assertThat(contar("""
				select count(*) from habilidade
				where etapa = ? and tipo = 'DISCIPLINA'
				  and campo_atuacao is not null and pratica_linguagem is not null
				""", ETAPA)).isEqualTo(391);
		assertThat(contar("""
				select count(*) from habilidade
				where etapa = ? and tipo = 'COMPUTACAO'
				  and (campo_atuacao is not null or pratica_linguagem is not null)
				""", ETAPA)).isZero();
		assertThat(contar("""
				select count(*) from habilidade
				where etapa = ? and tipo = 'COMPUTACAO' and eixo is null
				""", ETAPA)).isZero();
	}

	@Test
	void deveCarregarHabilidadeOficialDeLinguaPortuguesa() {
		assertThat(contar("""
				select count(*) from habilidade
				where codigo = 'EF67LP08' and tipo = 'DISCIPLINA'
				  and ano_inicial = 6 and ano_final = 7
				  and campo_atuacao = 'Campo jornalístico/midiático'
				  and pratica_linguagem = 'Leitura'
				""")).isEqualTo(1);
	}

	@Test
	void deveCarregarHabilidadeOficialDeComputacao() {
		assertThat(contar("""
				select count(*) from habilidade
				where codigo = 'EF06CO01' and tipo = 'COMPUTACAO'
				  and ano_inicial = 6 and ano_final = 6
				  and eixo = 'Pensamento Computacional'
				""")).isEqualTo(1);
	}

	@Test
	void checkDeAnosRejeitaAnoMeioNulo() {
		assertThatThrownBy(() -> jdbcTemplate.update("""
				insert into habilidade
					(id, tipo, codigo, descricao, etapa, ano_inicial, ano_final)
				values (?, 'DISCIPLINA', 'TSTCHECK', 'Teste', 'Etapa Teste', 5, null)
				""", UUID.randomUUID()))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void deveFiltrarHabilidadeOficialPorAnoViaHttp() throws Exception {
		mockMvc.perform(get("/api/v1/bncc/habilidades")
						.param("etapa", ETAPA)
						.param("ano", "7"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].codigo", hasItem("EF67LP08")));

		mockMvc.perform(get("/api/v1/bncc/habilidades")
						.param("etapa", ETAPA)
						.param("ano", "6")
						.param("tipo", "COMPUTACAO"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].codigo", hasItem("EF06CO01")));
	}

	private long contar(String sql, Object... argumentos) {
		Long total = jdbcTemplate.queryForObject(sql, Long.class, argumentos);
		return total == null ? 0 : total;
	}

}
