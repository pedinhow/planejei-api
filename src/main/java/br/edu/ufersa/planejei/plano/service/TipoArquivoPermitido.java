package br.edu.ufersa.planejei.plano.service;

import br.edu.ufersa.planejei.common.exception.RegraDeNegocioException;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Tipos de arquivo aceitos em materiais de apoio.
 *
 * <p>A extensão define o tipo canônico guardado no banco. O {@code Content-Type}
 * declarado pelo cliente é apenas conferido: quando vem genérico
 * ({@code application/octet-stream}) ou vazio, a extensão decide. Isso evita
 * confiar cegamente no navegador sem rejeitar uploads legítimos.</p>
 *
 * <p>O download sempre usa {@code Content-Disposition: attachment} e
 * {@code X-Content-Type-Options: nosniff}, então um arquivo renomeado não é
 * interpretado como HTML pelo navegador.</p>
 */
public enum TipoArquivoPermitido {

	PDF("pdf", "application/pdf"),
	DOC("doc", "application/msword"),
	DOCX("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
	ODT("odt", "application/vnd.oasis.opendocument.text"),
	TXT("txt", "text/plain"),
	PPT("ppt", "application/vnd.ms-powerpoint"),
	PPTX("pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation"),
	ODP("odp", "application/vnd.oasis.opendocument.presentation"),
	JPG("jpg", "image/jpeg"),
	JPEG("jpeg", "image/jpeg"),
	PNG("png", "image/png"),
	WEBP("webp", "image/webp");

	private static final String GENERICO = "application/octet-stream";

	private final String extensao;
	private final String contentType;

	TipoArquivoPermitido(String extensao, String contentType) {
		this.extensao = extensao;
		this.contentType = contentType;
	}

	public String extensao() {
		return extensao;
	}

	public String contentType() {
		return contentType;
	}

	/**
	 * Valida a extensão e o tipo declarado, devolvendo o tipo canônico.
	 */
	public static TipoArquivoPermitido validar(String nomeOriginal, String contentTypeDeclarado) {
		String extensao = extensaoDe(nomeOriginal);
		TipoArquivoPermitido tipo = Arrays.stream(values())
				.filter(candidato -> candidato.extensao.equals(extensao))
				.findFirst()
				.orElseThrow(() -> new RegraDeNegocioException(
						"Tipo de arquivo não permitido. Extensões aceitas: "
								+ extensoesAceitas()));

		String declarado = normalizar(contentTypeDeclarado);
		if (!declarado.isEmpty() && !declarado.equals(GENERICO)
				&& !declarado.equals(tipo.contentType)) {
			throw new RegraDeNegocioException(
					"O tipo declarado do arquivo não corresponde à extensão ."
							+ extensao);
		}
		return tipo;
	}

	/**
	 * Extrai a extensão em minúsculas, sem o ponto.
	 */
	public static String extensaoDe(String nomeOriginal) {
		if (nomeOriginal == null) {
			return "";
		}
		int ponto = nomeOriginal.lastIndexOf('.');
		if (ponto < 0 || ponto == nomeOriginal.length() - 1) {
			return "";
		}
		return nomeOriginal.substring(ponto + 1).toLowerCase(Locale.ROOT);
	}

	private static String normalizar(String contentType) {
		if (contentType == null) {
			return "";
		}
		int pontoVirgula = contentType.indexOf(';');
		String tipo = pontoVirgula >= 0
				? contentType.substring(0, pontoVirgula)
				: contentType;
		tipo = tipo.trim().toLowerCase(Locale.ROOT);
		return tipo.equals("image/jpg") ? "image/jpeg" : tipo;
	}

	private static String extensoesAceitas() {
		return Arrays.stream(values())
				.map(TipoArquivoPermitido::extensao)
				.distinct()
				.collect(Collectors.joining(", "));
	}

}
