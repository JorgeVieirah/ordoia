# Plano de testes da v0.1.0

## Três camadas

| Camada | O que é | Onde roda | Quem roda |
|---|---|---|---|
| **Unidade** | Testes da lógica: banco Room, regras de repetição, ViewModels das telas | No CI, a cada PR, com Robolectric (Android simulado na JVM, sem emulador) | Automático |
| **Interface** | Um robô abre a tela em Compose, toca nos botões e confere o que aparece | No CI, a cada PR, também com Robolectric | Automático |
| **Celular** | Uso real do APK, seguindo o [roteiro](roteiro-celular.md) | No celular do Jorge | Jorge |

O CI (`.github/workflows/ci.yml`) roda lint, testes e gera o APK. Um PR só vai para o merge com o CI verde.

**Fora do escopo da v0.1.0:** testes num emulador dentro do CI (lentos e instáveis), testes de desempenho e de acessibilidade automatizados. A acessibilidade básica (textos dos ícones para o leitor de tela) é conferida no roteiro do celular.

## Cobertura por história

Legenda: ✅ existe · 🔜 entra nesta frente (PR indicado) · 📱 conferido no roteiro do celular

| História | Unidade | Interface | Celular |
|---|---|---|---|
| H01 Dados salvos no celular, sem internet | ✅ `TaskRepositoryTest`, `ListAndProfileRepositoryTest` · 🔜 PR 2: o app não declara a permissão de internet | | 📱 modo avião e reiniciar |
| H02 Listas iniciais no primeiro uso | ✅ `primeiro_uso_cria_as_3_listas_uma_vez_so` | 🔜 PR 3 | 📱 |
| H03 Nome e cor no primeiro uso | ✅ `OnboardingViewModelTest`, `SettingsViewModelTest` | 🔜 PR 3: preencher e pular | 📱 |
| H04 Capturar só com o título | ✅ `TodayViewModelTest`, `InboxViewModelTest` · 🔜 PR 2: `CaptureViewModel` | 🔜 PR 3: botão + e campo | 📱 |
| H05 Captura no contexto da tela | ✅ Hoje e Lista · 🔜 PR 2: `CaptureViewModel` | | 📱 |
| H06 Organizar a Caixa de entrada | ✅ `InboxViewModelTest` | | 📱 |
| H07 Etiquetas | ✅ `etiqueta_e_reaproveitada...`, `ListsViewModelTest` · 🔜 PR 2: `TagViewModel` | | 📱 |
| H08 Ver o dia de hoje | ✅ `hoje_mostra_atrasadas_primeiro...`, `TodayViewModelTest` | 🔜 PR 3: lista vazia e contador | 📱 |
| H09 Concluir e desfazer | ✅ `concluir_e_desfazer`, `concluir_atualiza_o_contador...` | 🔜 PR 3: tocar no círculo e Desfazer | 📱 |
| H10 Tarefa que se repete | ✅ `RecurrenceCalculatorTest`, repetição no `TaskRepositoryTest` | | 📱 |
| H11 Adiar para amanhã | ✅ `adiar_manda_para_amanha...` · 🔜 PR 2: aparece em Próximos | 🔜 PR 3 | 📱 |
| H12 Editar e excluir tarefa | ✅ `TaskDetailViewModelTest`, `excluir_some_de_todas_as_telas...` | 🔜 PR 3: editar e excluir | 📱 |
| H13 Subtarefas e notas | ✅ `subtarefas_mostram_progresso...`, `concluir_com_subtarefas_abertas...` | | 📱 |
| H14 Criar e manter listas | ✅ `ListsViewModelTest`, `ListDetailViewModelTest` | | 📱 |
| H15 Arquivar lista | ✅ `arquivada_aparece_e_reativa`, `lista_arquivada_some...` | 🔜 PR 3 | 📱 |
| H16 Ver os próximos dias | ✅ `proximos_dias_traz_7_dias...` · 🔜 PR 2: `UpcomingViewModel` | | 📱 |
| H17 Apagar todos os dados | ✅ `apagar_todos_os_dados...`, `apagar_exige_a_palavra...` | 🔜 PR 3: digitar APAGAR | 📱 |

Pontos de atenção:

- H04: o campo rápido de Hoje e da Lista fica aberto depois de salvar; a janela do botão + fecha. O Jorge decidiu em 22/12 manter assim: o critério "o campo fica aberto" vale para o campo rápido.
- H09: em Hoje a tarefa concluída sai da lista e entra no contador; riscada no fim só nas telas Lista e Etiqueta. O Jorge decidiu em 25/12 manter assim.
- H16: "mudar o prazo a partir dos Próximos dias" hoje acontece abrindo a tarefa (tela Tarefa → Prazo). O roteiro (item 7.3) confere se isso basta para o Jorge.

## PRs desta frente

1. **PR 1 (este):** documentos de qualidade e formulário de bug.
2. **PR 2:** testes de `UpcomingViewModel`, `CaptureViewModel` e `TagViewModel`, verificação de que o app não pede internet, e o medidor de cobertura Kover com relatório no CI.
3. **PR 3:** testes de interface em Compose (Robolectric) dos fluxos: primeiro uso, capturar, concluir e desfazer, adiar, editar e excluir, arquivar lista, apagar dados.
4. **PRs de correção:** um por bug crítico achado no roteiro do celular.

## Critério de pronto da A6

- CI verde na `main` com os testes dos PRs 2 e 3.
- Roteiro do celular executado pelo Jorge num APK da `main`, com todos os itens marcados ou com bug registrado.
- Nenhum bug **Crítico** aberto (ver [bugs](bugs.md)).
- [Checklist de release](checklist-release.md) completo até a parte da A6.
- Relatório `relatorios/v0.1.0.md` aprovado pelo Jorge.
