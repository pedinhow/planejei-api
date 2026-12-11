package br.edu.ufersa.planejei.common;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Classificação tolerante de etapa/ano usada na integridade curricular.
 *
 * <p>As etapas canônicas do catálogo BNCC carregado são as mesmas expostas
 * pela interface. Para evitar que rótulos históricos ("EF1", "Etapa Teste",
 * "Ensino Fundamental – Anos Iniciais") impeçam a criação de planos, uma
 * etapa só é comparada quando os dois lados são reconhecidos. O mesmo vale
 * para o ano: sem ano na turma ou sem faixa no conteúdo, a checagem é
 * ignorada (decisão registrada para turmas como "EJA" e "Multisseriada").</p>
 */
public final class ClassificacaoCurricular {

	public static final String EDUCACAO_INFANTIL = "Educação Infantil";
	public static final String ENSINO_FUNDAMENTAL = "Ensino Fundamental";
	public static final String ENSINO_MEDIO = "Ensino Médio";

	private static final Pattern ANO_ANTES = Pattern.compile("([1-9])[^0-9]*ano");
	private static final Pattern ANO_DEPOIS = Pattern.compile("ano[^0-9]*([1-9])");
	private static final Pattern SIGLA_EI = Pattern.compile("(^|[^a-z])ei([^a-z]|$)");

	private ClassificacaoCurricular() {
	}

	/** Remove acentos, caixa e pontuação para comparação entre rótulos. */
	public static String normalizar(String valor) {
		if (valor == null) {
			return "";
		}
		String semAcento = Normalizer.normalize(valor, Normalizer.Form.NFD)
				.replaceAll("\\p{M}", "");
		return semAcento.toLowerCase(Locale.ROOT)
				.replaceAll("[^a-z0-9]+", " ")
				.trim();
	}

	/** Devolve a etapa canônica, ou {@code null} se o rótulo não for reconhecido. */
	public static String etapaCanonical(String valor) {
		return switch (normalizar(valor)) {
			case "educacao infantil" -> EDUCACAO_INFANTIL;
			case "ensino fundamental" -> ENSINO_FUNDAMENTAL;
			case "ensino medio" -> ENSINO_MEDIO;
			default -> null;
		};
	}

	/** Deriva a etapa a partir do texto livre {@code anoSerie}. */
	public static String etapaDeAnoSerie(String anoSerie) {
		String texto = normalizar(anoSerie);
		if (texto.isEmpty()) {
			return null;
		}
		if (texto.contains("infantil") || SIGLA_EI.matcher(texto).find()) {
			return EDUCACAO_INFANTIL;
		}
		if (texto.contains("ensino medio")) {
			return ENSINO_MEDIO;
		}
		if (texto.contains("ensino fundamental") || anoDeAnoSerie(anoSerie) != null) {
			return ENSINO_FUNDAMENTAL;
		}
		return null;
	}

	/** Deriva um ano de 1 a 9, ou {@code null} quando o texto não é inequívoco. */
	public static Integer anoDeAnoSerie(String anoSerie) {
		String texto = normalizar(anoSerie);
		if (texto.isEmpty()) {
			return null;
		}
		Integer ano = extrairAno(ANO_ANTES.matcher(texto));
		return ano != null ? ano : extrairAno(ANO_DEPOIS.matcher(texto));
	}

	private static Integer extrairAno(Matcher matcher) {
		if (!matcher.find()) {
			return null;
		}
		int ano = Integer.parseInt(matcher.group(1));
		return ano >= 1 && ano <= 9 ? ano : null;
	}

	/**
	 * Etapas divergentes só bloqueiam quando as duas são canônicas. O catálogo
	 * real usa sempre etapas canônicas; rótulos de dados históricos são
	 * preservados sem restrição.
	 */
	public static boolean etapaCompativel(String etapaTurma, String etapaConteudo) {
		String turma = etapaCanonical(etapaTurma);
		String conteudo = etapaCanonical(etapaConteudo);
		return turma == null || conteudo == null || turma.equals(conteudo);
	}

	/** Ano da turma deve estar na faixa da habilidade, quando ambas existem. */
	public static boolean anoCompativel(Integer anoTurma, Integer anoInicial, Integer anoFinal) {
		if (anoTurma == null || (anoInicial == null && anoFinal == null)) {
			return true;
		}
		int inicio = anoInicial == null ? 1 : anoInicial;
		int fim = anoFinal == null ? 9 : anoFinal;
		if (inicio > fim) {
			int temporario = inicio;
			inicio = fim;
			fim = temporario;
		}
		return anoTurma >= inicio && anoTurma <= fim;
	}

}
