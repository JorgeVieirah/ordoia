# 0003. Modelo de dados local (Room)

- Data: 2026-12-19
- Estado: aceita

## Contexto

A Fase 1 guarda tudo no celular (ver 0002). A Fase 2 vai sincronizar com o Supabase, então o modelo precisa aceitar isso sem migração pesada. Proposta aprovada pelo Jorge: [A4 Modelo de dados do OrdoIA](https://claude.ai/artifact/2d19UWD9J1w72QEGUXNpm2).

## Decisão

- Seis tabelas: `lists`, `tasks`, `subtasks`, `tags`, `task_tags` e `profile` (uma linha).
- Ids em UUID (texto) e `createdAt`/`updatedAt` em todas as tabelas de conteúdo.
- A Caixa de entrada não é uma lista: é toda tarefa com `listId` vazio.
- Excluir tarefa preenche `deletedAt`; o Desfazer limpa o campo e as excluídas há mais de 30 dias são apagadas ao abrir o app.
- Repetição diária, semanal (dias escolhidos) e mensal (dia de referência, com o último dia do mês quando ele não existe). Ao concluir, a próxima ocorrência copia lista, prioridade, etiquetas, notas e subtarefas desmarcadas. Concluída com atraso, a próxima data que já passou volta com um aviso para a tela pedir um novo prazo, com sugestão a partir de hoje.
- Metas longas usam uma lista com uma tarefa por passo; subtarefas não têm prazo próprio.
- As telas usam só os repositórios (`TaskRepository`, `ListRepository`, `TagRepository`, `ProfileRepository`), injetados pelo Hilt.

## Consequências

Os testes do banco rodam na JVM com Robolectric, no mesmo `testDebugUnitTest` do CI. O esquema exportado em `app/schemas/` deve entrar no repositório a cada versão nova do banco.
