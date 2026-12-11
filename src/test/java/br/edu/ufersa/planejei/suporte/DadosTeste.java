package br.edu.ufersa.planejei.suporte;

import br.edu.ufersa.planejei.auditoria.entity.LogAuditoria;
import br.edu.ufersa.planejei.bimestre.entity.Bimestre;
import br.edu.ufersa.planejei.bncc.entity.Habilidade;
import br.edu.ufersa.planejei.bncc.entity.ObjetoConhecimento;
import br.edu.ufersa.planejei.bncc.entity.TipoObjetoConhecimento;
import br.edu.ufersa.planejei.disciplina.entity.Disciplina;
import br.edu.ufersa.planejei.escola.entity.Escola;
import br.edu.ufersa.planejei.plano.entity.Atividade;
import br.edu.ufersa.planejei.plano.entity.MaterialApoio;
import br.edu.ufersa.planejei.plano.entity.PlanoDeAula;
import br.edu.ufersa.planejei.plano.entity.StatusPlanoDeAula;
import br.edu.ufersa.planejei.turma.entity.Turma;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import jakarta.persistence.EntityManager;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Fábrica de dados para os testes de repositório.
 *
 * <p>Cada método persiste a entidade e a devolve. Os testes rodam em
 * transação com rollback, então os dados não saem do teste.</p>
 */
public final class DadosTeste {

	private DadosTeste() {
	}

	public static Usuario usuario(EntityManager em, String email) {
		Usuario usuario = new Usuario();
		usuario.setNome("Professor de Teste");
		usuario.setEmail(email);
		usuario.setSenhaHash("hash-de-teste");
		em.persist(usuario);
		return usuario;
	}

	public static Usuario usuario(EntityManager em) {
		return usuario(em, "u-" + UUID.randomUUID() + "@planejei.local");
	}

	public static Escola escola(EntityManager em, Usuario usuario, String nome) {
		Escola escola = new Escola();
		escola.setUsuario(usuario);
		escola.setNome(nome);
		em.persist(escola);
		return escola;
	}

	public static Escola escola(EntityManager em, Usuario usuario) {
		return escola(em, usuario, "Escola " + UUID.randomUUID());
	}

	public static Turma turma(EntityManager em, Escola escola, String nome, String anoSerie) {
		Turma turma = new Turma();
		turma.setNome(nome);
		turma.setAnoSerie(anoSerie);
		turma.setEscola(escola);
		em.persist(turma);
		return turma;
	}

	public static Turma turma(EntityManager em, Escola escola) {
		return turma(em, escola, "A", "5º ano");
	}

	public static Disciplina portugues(EntityManager em) {
		return em.createQuery("select d from Disciplina d where d.nome = :nome", Disciplina.class)
				.setParameter("nome", "Português")
				.getSingleResult();
	}

	public static Bimestre bimestre(EntityManager em, Usuario usuario, String nome,
			LocalDate inicio, LocalDate fim) {
		Bimestre bimestre = new Bimestre();
		bimestre.setNome(nome);
		bimestre.setDataInicio(inicio);
		bimestre.setDataFim(fim);
		bimestre.setUsuario(usuario);
		em.persist(bimestre);
		return bimestre;
	}

	public static Bimestre bimestre(EntityManager em, Usuario usuario) {
		return bimestre(em, usuario, "1º bimestre",
				LocalDate.of(2026, 2, 1), LocalDate.of(2026, 4, 30));
	}

	public static ObjetoConhecimento objeto(EntityManager em, Disciplina disciplina,
			TipoObjetoConhecimento tipo, String etapa, String nome) {
		ObjetoConhecimento objeto = new ObjetoConhecimento();
		objeto.setTipo(tipo);
		objeto.setEtapa(etapa);
		objeto.setNome(nome);
		objeto.setDisciplina(disciplina);
		em.persist(objeto);
		return objeto;
	}

	public static ObjetoConhecimento objeto(EntityManager em, TipoObjetoConhecimento tipo,
			String etapa, String nome) {
		return objeto(em, null, tipo, etapa, nome);
	}

	public static Habilidade habilidade(EntityManager em, TipoObjetoConhecimento tipo,
			String codigo, String etapa) {
		Habilidade habilidade = new Habilidade();
		habilidade.setTipo(tipo);
		habilidade.setCodigo(codigo);
		habilidade.setDescricao("Habilidade de teste " + codigo);
		habilidade.setEtapa(etapa);
		em.persist(habilidade);
		return habilidade;
	}

	public static PlanoDeAula plano(EntityManager em, Usuario usuario, Turma turma,
			Disciplina disciplina, LocalDate data, StatusPlanoDeAula status) {
		PlanoDeAula plano = new PlanoDeAula();
		plano.setTitulo("Plano " + UUID.randomUUID());
		plano.setDataExecucao(data);
		plano.setUsuario(usuario);
		plano.setTurma(turma);
		plano.setDisciplina(disciplina);
		plano.setStatus(status);
		em.persist(plano);
		return plano;
	}

	public static PlanoDeAula plano(EntityManager em, Usuario usuario, Turma turma,
			Disciplina disciplina, LocalDate data) {
		return plano(em, usuario, turma, disciplina, data, StatusPlanoDeAula.RASCUNHO);
	}

	public static Atividade atividade(EntityManager em, PlanoDeAula plano, String descricao,
			boolean avaliativa, boolean sugerida) {
		Atividade atividade = new Atividade();
		atividade.setDescricao(descricao);
		atividade.setAvaliativa(avaliativa);
		atividade.setSugerida(sugerida);
		atividade.setPlanoDeAula(plano);
		em.persist(atividade);
		return atividade;
	}

	public static MaterialApoio material(EntityManager em, PlanoDeAula plano, String nome) {
		MaterialApoio material = new MaterialApoio();
		material.setNomeOriginal(nome);
		material.setContentType("application/pdf");
		material.setTamanho(100);
		material.setCaminho("/materiais/" + nome);
		material.setPlanoDeAula(plano);
		em.persist(material);
		return material;
	}

	public static LogAuditoria log(EntityManager em, Usuario usuario, String acao,
			String entidade, UUID entidadeId) {
		LogAuditoria log = new LogAuditoria();
		log.setUsuario(usuario);
		log.setAcao(acao);
		log.setEntidade(entidade);
		log.setEntidadeId(entidadeId);
		log.setDetalhes("{\"acao\":\"" + acao + "\"}");
		log.setIp("127.0.0.1");
		em.persist(log);
		return log;
	}

}
