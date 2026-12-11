# Dados de referência da BNCC

Esta pasta guarda os arquivos de origem usados para gerar a carga da Etapa 10.
Eles **não são lidos em tempo de execução**: o script `scripts/gerar-carga-bncc.py`
os transforma na migração `V10__semear_bncc_ensino_fundamental.sql`.

A `V13__completar_objetos_computacao.sql` complementa a carga: insere os quatro
objetos agrupadores que o gerador não incluía e preenche o eixo dos objetos de
Computação. Ela é manual e não é gerada por este script.

A `V16__bncc_educacao_infantil_e_componentes.sql` amplia o catálogo de forma
**aditiva**, gerada por `scripts/gerar-carga-bncc-completa.py`:
- insere as disciplinas dos demais componentes do Ensino Fundamental, com
  `selecionavel = false` (somente Português continua selecionável);
- importa todos os componentes do EF, armazenados para expansão futura;
- importa os 11 objetivos de Computação da Educação Infantil como habilidades
  com etapa "Educação Infantil" e ano nulo (o modelo unificado representa
  objetivos e habilidades na mesma entidade, distinguidos pela etapa);
- preserva a hierarquia `pai_id` dos objetos de Computação (V16 adiciona a
  coluna e preenche as 30 relações presentes no dataset);
- **não importa as 26 habilidades de Ensino Médio**.

## Fonte

- Projeto: [bncc-dev/bncc-dados](https://github.com/bncc-dev/bncc-dados)
- Release dos dados: `dados-2026.08` (formato `schema-v1.1.0`)
- DOI: [10.5281/zenodo.21625233](https://doi.org/10.5281/zenodo.21625233)
- Licença dos dados: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)
- Mantenedor: Profy Tecnologias Educacionais Ltda.

Os textos normativos da BNCC são atos oficiais e não são protegidos por
direito autoral (art. 8º, IV, da Lei 9.610/98). A licença CC BY 4.0 cobre a
compilação, a estruturação e a curadoria do dataset.

## Arquivos

| Arquivo | Origem no dataset | Uso nesta etapa |
|---|---|---|
| `ensino-fundamental.json` | `dados/bncc-2018/ensino-fundamental.json` | 1.304 habilidades dos 9 componentes do Ensino Fundamental e seus objetos de conhecimento |
| `computacao.json` | `dados/computacao-2022/computacao.json` | 104 habilidades do EF, 11 objetivos da Educação Infantil, 3 eixos e 59 objetos de conhecimento; `habilidades_em` (26) **não é importado** |

O dataset completo contém também Ensino Médio. O Planejei trabalha apenas com
Educação Infantil e Ensino Fundamental. Nesta versão somente Português é
selecionável como disciplina dos planos, mas os demais componentes ficam
armazenados para ativação futura pela coluna `disciplina.selecionavel`.

### Volumes importados

| Etapa / origem | Habilidades ou objetivos | Objetos de conhecimento | Vínculos |
|---|---:|---:|---:|
| Ensino Fundamental — Português | 391 | 159 | 425 |
| Ensino Fundamental — 8 outros componentes | 913 | 616 | 1.350 |
| Ensino Fundamental — Computação | 104 | 59 | 104 |
| Educação Infantil — Computação | 11 | 0 | 0 |
| **Total no catálogo** | **1.419** | **834** | **1.879** |

Os três eixos oficiais da Computação — Pensamento Computacional, Mundo Digital
e Cultura Digital — aparecem em `habilidade.eixo` e `objeto_conhecimento.eixo`
e podem ser filtrados pela API (`?eixo=`) e pela interface.

> Observação sobre a versão: os arquivos versionados trazem
> `vigencia.desde = dados-2026.07` internamente, enquanto a documentação da
> release cita `dados-2026.08`. A divergência está registrada e depende de
> confirmação com a orientadora; o conteúdo dos arquivos locais é a fonte
> efetiva das migrações.

## Como regenerar a migração

Na raiz do repositório:

```powershell
python scripts/gerar-carga-bncc.py
```

O script valida as contagens esperadas e reescreve a migração V10. Rode-o
apenas quando os arquivos de origem mudarem; a migração gerada é versionada e
não deve ser editada à mão. A V13 é um complemento manual e permanece válida
mesmo que a V10 seja regenerada.

Para regenerar a carga aditiva V16 (todos os componentes do EF, EI e
hierarquia), use:

```powershell
python scripts/gerar-carga-bncc-completa.py
```

Ela não altera V10/V13 e usa `ON CONFLICT DO NOTHING` para preservar vínculos
existentes.
