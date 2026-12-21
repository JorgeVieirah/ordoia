# Bugs: como registrar e como priorizar

## Como registrar

1. No GitHub, abra **Issues → New issue → Bug**.
2. Preencha o que aconteceu, os passos, o que era esperado, a história afetada e a gravidade.
3. Se puder, anexe um print ou uma gravação de tela (dá para arrastar a imagem para o campo de texto).

Pelo celular funciona igual no app do GitHub ou no navegador.

## Gravidade

| Gravidade | Quando usar | Exemplo | Efeito na versão |
|---|---|---|---|
| **Crítico** | O app fecha sozinho, perde dados, ou uma história de prioridade Alta não funciona | Tarefa some depois de reiniciar o celular | **Bloqueia** a versão: corrigir antes de publicar |
| **Alto** | Um critério de aceite não é cumprido, mas dá para contornar | Adiar não funciona para atrasadas, mas dá para mudar o prazo na tela da Tarefa | O Jorge decide se bloqueia |
| **Médio** | Algo errado que não impede o uso | Contador com o número certo e o texto errado | Pode ficar para a próxima versão |
| **Baixo** | Detalhe visual ou de texto | Ícone desalinhado | Próxima versão |

## Caminho de um bug

1. Aberto com a etiqueta `bug` e a gravidade escolhida.
2. Entra no [quadro](https://github.com/users/JorgeVieirah/projects/1) em **Backlog** (ou **Pronto para fazer**, se for Crítico).
3. A correção vem num PR com `fix:` no título e `Fecha #número` na descrição.
4. O Jorge testa, aprova e faz o merge; a issue fecha sozinha.
