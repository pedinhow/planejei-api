package br.edu.ufersa.planejei.plano.service;

import br.edu.ufersa.planejei.armazenamento.ArquivoTransacional;
import br.edu.ufersa.planejei.armazenamento.ArmazenamentoArquivos;
import br.edu.ufersa.planejei.auditoria.service.LogAuditoriaService;
import br.edu.ufersa.planejei.common.exception.ArquivoMuitoGrandeException;
import br.edu.ufersa.planejei.common.exception.ConflitoException;
import br.edu.ufersa.planejei.common.exception.RecursoNaoEncontradoException;
import br.edu.ufersa.planejei.common.exception.RegraDeNegocioException;
import br.edu.ufersa.planejei.config.UploadProperties;
import br.edu.ufersa.planejei.plano.dto.MaterialMapper;
import br.edu.ufersa.planejei.plano.dto.MaterialResumo;
import br.edu.ufersa.planejei.plano.entity.MaterialApoio;
import br.edu.ufersa.planejei.plano.entity.PlanoDeAula;
import br.edu.ufersa.planejei.plano.entity.StatusPlanoDeAula;
import br.edu.ufersa.planejei.plano.repository.MaterialApoioRepository;
import br.edu.ufersa.planejei.plano.repository.PlanoDeAulaRepository;
import br.edu.ufersa.planejei.plano.service.command.DadosMaterialCommand;
import br.edu.ufersa.planejei.turma.entity.Turma;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Regras dos materiais de apoio do plano (RF022).
 *
 * <p>O material pertence ao plano e o dono é o dono do plano. Plano arquivado
 * não aceita upload nem remoção, mas continua permitindo download. O conteúdo
 * vai para o {@link ArmazenamentoArquivos}; o banco guarda apenas metadados e o
 * caminho relativo.</p>
 */
@Service
public class MaterialApoioService {

	private static final int NOME_MAXIMO = 255;

	private final MaterialApoioRepository materialApoioRepository;
	private final PlanoDeAulaRepository planoDeAulaRepository;
	private final ArmazenamentoArquivos armazenamento;
	private final UploadProperties uploadProperties;
	private final LogAuditoriaService logAuditoriaService;

	public MaterialApoioService(MaterialApoioRepository materialApoioRepository,
			PlanoDeAulaRepository planoDeAulaRepository,
			ArmazenamentoArquivos armazenamento,
			UploadProperties uploadProperties,
			LogAuditoriaService logAuditoriaService) {
		this.materialApoioRepository = materialApoioRepository;
		this.planoDeAulaRepository = planoDeAulaRepository;
		this.armazenamento = armazenamento;
		this.uploadProperties = uploadProperties;
		this.logAuditoriaService = logAuditoriaService;
	}

	@Transactional(readOnly = true)
	public List<MaterialResumo> listarRespostas(UUID planoId, UUID usuarioId) {
		garantirPlano(planoId, usuarioId);
		return materialApoioRepository.findByPlanoDeAulaIdOrderByCriadoEmAsc(planoId)
				.stream()
				.map(MaterialMapper::toResumo)
				.toList();
	}

	@Transactional(readOnly = true)
	public MaterialResumo buscarResposta(UUID planoId, UUID materialId, UUID usuarioId) {
		return MaterialMapper.toResumo(buscarDoUsuario(planoId, materialId, usuarioId));
	}

	@Transactional
	public MaterialApoio adicionar(UUID planoId, DadosMaterialCommand comando,
			UUID usuarioId) {
		PlanoDeAula plano = garantirPlano(planoId, usuarioId);
		validarPlanoEditavel(plano);

		String nome = normalizarNome(comando.nomeOriginal());
		validarTamanho(comando.tamanho());
		TipoArquivoPermitido tipo = TipoArquivoPermitido.validar(nome, comando.contentType());

		String caminho = planoId + "/" + UUID.randomUUID();
		try (InputStream conteudo = comando.conteudo()) {
			armazenamento.salvar(caminho, conteudo);
		} catch (IOException ex) {
			armazenamento.remover(caminho);
			throw new UncheckedIOException("Falha ao ler o arquivo enviado", ex);
		} catch (RuntimeException ex) {
			// O save pode ter deixado um arquivo parcial; o rollback ainda não
			// foi iniciado, então limpamos aqui.
			armazenamento.remover(caminho);
			throw ex;
		}
		// Se o commit falhar depois da gravação, o arquivo não pode ficar órfão.
		ArquivoTransacional.removerSeRollback(armazenamento, caminho);

		try {
			MaterialApoio material = new MaterialApoio();
			material.setNomeOriginal(nome);
			material.setContentType(tipo.contentType());
			material.setTamanho(comando.tamanho());
			material.setCaminho(caminho);
			material.setPlanoDeAula(plano);
			plano.getMateriais().add(material);
			materialApoioRepository.saveAndFlush(material);

			logAuditoriaService.registrar(usuarioId, "UPLOAD", "MaterialApoio",
					material.getId(), Map.of(
							"planoDeAulaId", planoId.toString(),
							"nomeOriginal", material.getNomeOriginal(),
							"contentType", material.getContentType(),
							"tamanho", material.getTamanho()));
			return material;
		} catch (RuntimeException ex) {
			armazenamento.remover(caminho);
			throw ex;
		}
	}

	@Transactional
	public ArquivoMaterial baixar(UUID planoId, UUID materialId, UUID usuarioId) {
		MaterialApoio material = buscarDoUsuario(planoId, materialId, usuarioId);
		Resource conteudo = armazenamento.carregar(material.getCaminho());

		logAuditoriaService.registrar(usuarioId, "DOWNLOAD", "MaterialApoio",
				material.getId(), Map.of(
						"planoDeAulaId", planoId.toString(),
						"nomeOriginal", material.getNomeOriginal()));
		return new ArquivoMaterial(material, conteudo);
	}

	@Transactional
	public void remover(UUID planoId, UUID materialId, UUID usuarioId) {
		MaterialApoio material = buscarDoUsuario(planoId, materialId, usuarioId);
		validarPlanoEditavel(material.getPlanoDeAula());
		String caminho = material.getCaminho();

		material.getPlanoDeAula().getMateriais().remove(material);
		materialApoioRepository.delete(material);
		materialApoioRepository.flush();

		logAuditoriaService.registrar(usuarioId, "REMOVER", "MaterialApoio", materialId,
				Map.of(
						"planoDeAulaId", planoId.toString(),
						"nomeOriginal", material.getNomeOriginal()));
		// A linha só deixa de existir de fato no commit. Até lá, o arquivo
		// precisa continuar disponível para o caso de rollback.
		ArquivoTransacional.removerAposCommit(armazenamento, caminho);
	}

	private PlanoDeAula garantirPlano(UUID planoId, UUID usuarioId) {
		return planoDeAulaRepository.findByIdAndUsuarioId(planoId, usuarioId)
				.orElseThrow(() -> new RecursoNaoEncontradoException(
						"Plano de aula não encontrado"));
	}

	private MaterialApoio buscarDoUsuario(UUID planoId, UUID materialId, UUID usuarioId) {
		garantirPlano(planoId, usuarioId);
		MaterialApoio material = materialApoioRepository.findById(materialId)
				.orElseThrow(() -> new RecursoNaoEncontradoException(
						"Material não encontrado"));
		if (!material.getPlanoDeAula().getId().equals(planoId)) {
			throw new RecursoNaoEncontradoException("Material não encontrado");
		}
		return material;
	}

	private void validarPlanoEditavel(PlanoDeAula plano) {
		if (plano.getStatus() == StatusPlanoDeAula.ARQUIVADO) {
			throw new ConflitoException("Plano arquivado não pode ser alterado");
		}
		Turma turma = plano.getTurma();
		if (turma != null && (turma.isArquivado()
				|| (turma.getEscola() != null && turma.getEscola().isArquivado()))) {
			throw new ConflitoException(
					"Turma ou escola arquivada não permite alterar materiais");
		}
	}

	private void validarTamanho(long tamanho) {
		if (tamanho <= 0) {
			throw new RegraDeNegocioException("O arquivo está vazio");
		}
		if (tamanho > uploadProperties.tamanhoMaximo().toBytes()) {
			throw new ArquivoMuitoGrandeException(
					"O arquivo excede o limite de " + uploadProperties.tamanhoMaximo());
		}
	}

	/**
	 * Remove diretórios e caracteres de controle do nome enviado. O caminho
	 * físico nunca usa esse nome: é sempre {@code planoId/uuid}.
	 */
	private static String normalizarNome(String nomeOriginal) {
		if (nomeOriginal == null || nomeOriginal.isBlank()) {
			throw new RegraDeNegocioException("O arquivo é obrigatório");
		}
		String nome = nomeOriginal.replace('\\', '/');
		int barra = nome.lastIndexOf('/');
		if (barra >= 0) {
			nome = nome.substring(barra + 1);
		}
		nome = nome.replaceAll("\\p{Cntrl}", "").trim();
		if (nome.isBlank() || nome.equals(".") || nome.equals("..")) {
			throw new RegraDeNegocioException("Nome de arquivo inválido");
		}
		if (nome.length() > NOME_MAXIMO) {
			throw new RegraDeNegocioException(
					"O nome do arquivo deve ter no máximo " + NOME_MAXIMO + " caracteres");
		}
		return nome;
	}

}
