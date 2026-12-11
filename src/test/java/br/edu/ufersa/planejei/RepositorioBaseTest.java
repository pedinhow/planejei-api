package br.edu.ufersa.planejei;

import br.edu.ufersa.planejei.bimestre.entity.Bimestre;
import br.edu.ufersa.planejei.bimestre.repository.BimestreRepository;
import br.edu.ufersa.planejei.disciplina.entity.Disciplina;
import br.edu.ufersa.planejei.disciplina.repository.DisciplinaRepository;
import br.edu.ufersa.planejei.escola.entity.Escola;
import br.edu.ufersa.planejei.escola.repository.EscolaRepository;
import br.edu.ufersa.planejei.suporte.DadosTeste;
import br.edu.ufersa.planejei.turma.entity.Turma;
import br.edu.ufersa.planejei.turma.repository.TurmaRepository;
import br.edu.ufersa.planejei.usuario.entity.Usuario;
import br.edu.ufersa.planejei.usuario.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Testa as consultas da base organizacional: usuário, escola, turma,
 * disciplina e bimestre.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RepositorioBaseTest {

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private EscolaRepository escolaRepository;

	@Autowired
	private TurmaRepository turmaRepository;

	@Autowired
	private DisciplinaRepository disciplinaRepository;

	@Autowired
	private BimestreRepository bimestreRepository;

	@Test
	void deveBuscarUsuarioPorEmailIgnorandoCaixa() {
		Usuario usuario = DadosTeste.usuario(entityManager, "Professor@Planejei.local");
		entityManager.flush();

		assertThat(usuarioRepository.findByEmailIgnoreCase("professor@planejei.local"))
				.contains(usuario);
		assertThat(usuarioRepository.existsByEmailIgnoreCase("PROFESSOR@PLANEJEI.LOCAL"))
				.isTrue();
	}

	@Test
	void deveListarEscolasETurmasDoUsuario() {
		Usuario usuario = DadosTeste.usuario(entityManager);
		Usuario outroUsuario = DadosTeste.usuario(entityManager);
		Escola escolaUm = DadosTeste.escola(entityManager, usuario, "Escola Um");
		Escola escolaDois = DadosTeste.escola(entityManager, outroUsuario, "Escola Dois");

		Turma turmaUm = DadosTeste.turma(entityManager, escolaUm, "A", "5º ano");
		Turma turmaDois = DadosTeste.turma(entityManager, escolaDois, "B", "6º ano");
		entityManager.flush();

		assertThat(escolaRepository.findByUsuarioId(usuario.getId()))
				.containsExactly(escolaUm);
		assertThat(escolaRepository.findByIdAndUsuarioId(escolaUm.getId(), usuario.getId()))
				.contains(escolaUm);
		assertThat(escolaRepository.findByIdAndUsuarioId(escolaDois.getId(), usuario.getId()))
				.isEmpty();

		assertThat(turmaRepository.findByUsuarioId(usuario.getId()))
				.containsExactly(turmaUm);
		assertThat(turmaRepository.findByEscolaIdOrderByNomeAsc(escolaUm.getId()))
				.containsExactly(turmaUm);
		assertThat(turmaRepository.findByIdAndEscolaId(turmaUm.getId(), escolaUm.getId()))
				.contains(turmaUm);
		assertThat(turmaRepository.findByIdAndEscolaId(turmaDois.getId(), escolaUm.getId()))
				.isEmpty();
	}

	@Test
	void deveBuscarBimestreVigentePorData() {
		Usuario usuario = DadosTeste.usuario(entityManager);
		Bimestre bimestre = DadosTeste.bimestre(entityManager, usuario, "1º bimestre",
				LocalDate.of(2026, 2, 1), LocalDate.of(2026, 4, 30));
		entityManager.flush();

		assertThat(bimestreRepository.buscarVigentes(usuario.getId(), LocalDate.of(2026, 3, 15)))
				.containsExactly(bimestre);
		assertThat(bimestreRepository.buscarVigentes(usuario.getId(), LocalDate.of(2026, 5, 1)))
				.isEmpty();
		assertThat(bimestreRepository.findByUsuarioIdOrderByDataInicioDesc(usuario.getId()))
				.containsExactly(bimestre);
		assertThat(bimestreRepository.findByUsuarioIdAndArquivadoFalseOrderByDataInicioDesc(
				usuario.getId())).containsExactly(bimestre);
		assertThat(bimestreRepository.findByIdAndUsuarioId(bimestre.getId(), usuario.getId()))
				.contains(bimestre);
		assertThat(bimestreRepository.findByIdAndUsuarioId(bimestre.getId(), UUID.randomUUID()))
				.isEmpty();

		bimestre.setArquivado(true);
		entityManager.flush();

		assertThat(bimestreRepository.findByUsuarioIdAndArquivadoFalseOrderByDataInicioDesc(
				usuario.getId())).isEmpty();
	}

	@Test
	void deveBuscarDisciplinaIgnorandoCaixa() {
		assertThat(disciplinaRepository.findByNomeIgnoreCase("português")).isPresent();
		assertThat(disciplinaRepository.existsByNomeIgnoreCase("PORTUGUÊS")).isTrue();
		assertThat(disciplinaRepository.findAllByOrderByNomeAsc()).isNotEmpty();
	}

	@Test
	void deveOrdenarDisciplinasPorNome() {
		Disciplina nova = new Disciplina();
		nova.setNome("Disciplina de Teste " + java.util.UUID.randomUUID());
		entityManager.persist(nova);
		entityManager.flush();

		var ordenadas = disciplinaRepository.findAllByOrderByNomeAsc();
		assertThat(ordenadas).contains(nova, DadosTeste.portugues(entityManager));
		assertThat(ordenadas).isSortedAccordingTo(
				java.util.Comparator.comparing(Disciplina::getNome));
	}

	@Test
	void deveOrdenarEscolasETurmasDoUsuario() {
		Usuario usuario = DadosTeste.usuario(entityManager);
		Escola zeta = DadosTeste.escola(entityManager, usuario, "Zeta");
		Escola alfa = DadosTeste.escola(entityManager, usuario, "Alfa");

		Turma zetaB = DadosTeste.turma(entityManager, zeta, "B", "6º ano");
		Turma zetaA = DadosTeste.turma(entityManager, zeta, "A", "5º ano");
		Turma alfaA = DadosTeste.turma(entityManager, alfa, "A", "5º ano");
		entityManager.flush();

		assertThat(escolaRepository.findByUsuarioId(usuario.getId()))
				.containsExactly(alfa, zeta);
		assertThat(turmaRepository.findByUsuarioId(usuario.getId()))
				.containsExactly(alfaA, zetaA, zetaB);
	}

	@Test
	void deveOrdenarBimestresPorDataInicioDesc() {
		Usuario usuario = DadosTeste.usuario(entityManager);
		Bimestre segundo = DadosTeste.bimestre(entityManager, usuario, "2º bimestre",
				LocalDate.of(2026, 5, 1), LocalDate.of(2026, 7, 15));
		Bimestre primeiro = DadosTeste.bimestre(entityManager, usuario, "1º bimestre",
				LocalDate.of(2026, 2, 1), LocalDate.of(2026, 4, 30));
		entityManager.flush();

		assertThat(bimestreRepository.findByUsuarioIdOrderByDataInicioDesc(usuario.getId()))
				.containsExactly(segundo, primeiro);
		assertThat(bimestreRepository
				.findByUsuarioIdAndArquivadoFalseOrderByDataInicioDesc(usuario.getId()))
				.containsExactly(segundo, primeiro);
	}

	@Test
	void deveIncluirBordasDoPeriodoNaBuscaVigente() {
		Usuario usuario = DadosTeste.usuario(entityManager);
		Bimestre bimestre = DadosTeste.bimestre(entityManager, usuario, "1º bimestre",
				LocalDate.of(2026, 2, 1), LocalDate.of(2026, 4, 30));
		entityManager.flush();

		assertThat(bimestreRepository.buscarVigentes(usuario.getId(), LocalDate.of(2026, 2, 1)))
				.containsExactly(bimestre);
		assertThat(bimestreRepository.buscarVigentes(usuario.getId(), LocalDate.of(2026, 4, 30)))
				.containsExactly(bimestre);
		assertThat(bimestreRepository.buscarVigentes(usuario.getId(), LocalDate.of(2026, 1, 31)))
				.isEmpty();
		assertThat(bimestreRepository.buscarVigentes(usuario.getId(), LocalDate.of(2026, 5, 1)))
				.isEmpty();
	}

	@Test
	void deveIsolarBimestresPorUsuario() {
		Usuario dono = DadosTeste.usuario(entityManager);
		Usuario outro = DadosTeste.usuario(entityManager);
		Bimestre bimestre = DadosTeste.bimestre(entityManager, dono);
		entityManager.flush();

		assertThat(bimestreRepository.findByUsuarioIdOrderByDataInicioDesc(outro.getId()))
				.isEmpty();
		assertThat(bimestreRepository.buscarVigentes(outro.getId(), LocalDate.of(2026, 3, 15)))
				.isEmpty();
		assertThat(bimestreRepository.findByIdAndUsuarioId(bimestre.getId(), outro.getId()))
				.isEmpty();
		assertThat(bimestreRepository.existsByIdAndUsuarioId(bimestre.getId(), outro.getId()))
				.isFalse();
	}

}
