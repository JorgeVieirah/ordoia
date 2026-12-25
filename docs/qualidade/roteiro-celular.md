# Roteiro de teste no celular

Leva uns 30 minutos. Marque cada item com `x` (ou anote o número do item que falhou). Para cada falha, abra um bug seguindo [bugs.md](bugs.md) e anote o número da issue ao lado do item.

**Versão testada:** commit `_______` · **Celular e Android:** `_______` · **Data:** `_______`

## 0. Preparar

- [ ] 0.1 Desinstalar o OrdoIA anterior (segurar o ícone → Desinstalar). Cada APK do CI vem com uma chave nova e não instala por cima.
- [ ] 0.2 No GitHub, abrir **Actions**, a execução do commit testado, e baixar o artefato `ordoia-debug-...` (vem em zip).
- [ ] 0.3 Abrir o zip no gerenciador de arquivos, tocar no `.apk` e instalar (permitir "instalar apps desconhecidos" se pedir).

## 1. Primeiro uso (H02, H03)

- [ ] 1.1 A tela "Bem-vindo ao OrdoIA" aparece, com campo de nome, cores e as listas Trabalho, Faculdade (IC) e Outros projetos.
- [ ] 1.2 Digitar um nome, escolher uma cor e tocar **Começar**. Abre a tela Hoje com "Olá, <nome>".
- [ ] 1.3 A cor escolhida aparece nos destaques (botão +, aba selecionada).
- [ ] 1.4 Fechar o app e abrir de novo: não mostra o primeiro uso de novo e as 3 listas não se duplicaram (aba Listas).

## 2. Capturar (H04, H05)

- [ ] 2.1 O botão + aparece em Hoje, Entrada, Próximos e dentro de uma lista; não aparece na aba Listas.
- [ ] 2.2 Em **Hoje**, tocar +, digitar um título e confirmar: a tarefa aparece em "Para hoje" na hora.
- [ ] 2.3 No campo "Anotar tarefa para hoje", no topo de Hoje (e no da Lista), salvar duas tarefas seguidas: o campo fica limpo e pronto para a próxima. Pelo botão +, a janela fecha depois de salvar (decisão do Jorge em 22/12).
- [ ] 2.4 Tentar salvar com o título vazio ou só com espaços: nada é salvo.
- [ ] 2.5 Em **Entrada** (ou Próximos), capturar uma tarefa: ela vai para a Caixa de entrada, sem lista e sem prazo.
- [ ] 2.6 Dentro da lista **Trabalho**, capturar uma tarefa: ela nasce na lista Trabalho.

## 3. Hoje (H08, H09, H11)

Antes: deixe pelo menos 3 tarefas para hoje com prioridades diferentes e 1 atrasada (na tela da Tarefa, prazo = ontem).

- [ ] 3.1 As atrasadas aparecem primeiro, destacadas; depois as de hoje. Em cada grupo: Alta, Média, Baixa, nenhuma.
- [ ] 3.2 Cada linha mostra título, a lista com a cor dela e a prioridade.
- [ ] 3.3 O contador mostra "X de Y feitas".
- [ ] 3.4 Tocar no círculo conclui: em Hoje a tarefa sai da lista e o contador muda na hora (decisão do Jorge em 25/12). Na tela de uma Lista, a concluída fica riscada no fim.
- [ ] 3.5 O aviso "Tarefa concluída" tem **Desfazer**; tocar nele reabre a tarefa.
- [ ] 3.6 Dentro de uma Lista, tocar no círculo de uma concluída reabre a tarefa.
- [ ] 3.7 Tocar no ícone de adiar (relógio com "z"): a tarefa some de Hoje e aparece amanhã em **Próximos**. Funciona também com a atrasada.
- [ ] 3.8 Trocar para o modo **Widgets** e voltar para **Lista**: os quadros mostram os mesmos números.
- [ ] 3.9 Concluir tudo de hoje (ou adiar): aparece "Nada para hoje".

## 4. Caixa de entrada (H06)

- [ ] 4.1 Mostra o total no topo e as tarefas mais novas primeiro.
- [ ] 4.2 Dar prazo e prioridade pelos botões da linha, sem abrir a tarefa: a tarefa continua na Entrada.
- [ ] 4.3 Dar uma lista: a tarefa sai da Entrada e aparece na lista. O aviso permite desfazer.
- [ ] 4.4 Entrada vazia mostra "Tudo organizado".

## 5. Tela da Tarefa (H07, H10, H12, H13)

- [ ] 5.1 Tocar numa tarefa abre a tela com título, lista, prazo, prioridade, etiquetas, repetição, subtarefas e notas.
- [ ] 5.2 Mudar o título e voltar: a mudança ficou salva, sem botão Salvar.
- [ ] 5.3 Tirar a lista: a tarefa volta para a Caixa de entrada.
- [ ] 5.4 Adicionar duas etiquetas (uma nova e uma existente) e remover uma. As etiquetas aparecem na linha da tarefa em Hoje, Entrada e Lista.
- [ ] 5.5 Tocar numa etiqueta abre a tela com as tarefas abertas que têm essa etiqueta.
- [ ] 5.6 Adicionar 3 subtarefas, marcar 1, reordenar e excluir 1. A linha da tarefa mostra o progresso (por exemplo 1/2).
- [ ] 5.7 Concluir a tarefa com subtarefa aberta: o app pergunta se conclui todas juntas.
- [ ] 5.8 Escrever notas com várias linhas; sair e voltar: o texto está lá.
- [ ] 5.9 Excluir a tarefa: aparece o aviso com **Desfazer**; desfazer traz de volta. Excluir de novo e não desfazer: some de todas as telas.

## 6. Repetição (H10)

- [ ] 6.1 Numa tarefa sem prazo, escolher "toda semana": o app coloca prazo de hoje e avisa.
- [ ] 6.2 Escolher dias da semana; não deixa ficar sem nenhum dia.
- [ ] 6.3 Concluir a tarefa repetida: aparece "Feita. A próxima ficou para ..." e a próxima tem a mesma lista, prioridade e etiquetas.
- [ ] 6.4 Desfazer a conclusão: a próxima ocorrência some, sem duplicar.
- [ ] 6.5 Tarefa diária com prazo de 3 dias atrás: ao concluir, o app avisa "Concluída com atraso" e oferece mudar o prazo.
- [ ] 6.6 Repetição mensal: conferir que a próxima cai no mês seguinte.

## 7. Próximos dias (H16)

- [ ] 7.1 Mostra 7 dias a partir de amanhã, com o nome do dia da semana.
- [ ] 7.2 Dias sem tarefa mostram "Livre".
- [ ] 7.3 Mudar o prazo de uma tarefa desta tela (tocar nela → Prazo): ela muda de dia. Anote se esse caminho é bom o bastante ou se quer um atalho direto na linha.

## 8. Listas (H14, H15)

- [ ] 8.1 A aba Listas mostra cada lista com a cor e o número de tarefas abertas.
- [ ] 8.2 Criar uma lista com nome e cor; nome vazio não cria.
- [ ] 8.3 No menu da lista: renomear e trocar a cor.
- [ ] 8.4 Tocar numa lista mostra as tarefas dela, abertas primeiro.
- [ ] 8.5 Arquivar uma lista com tarefa para hoje: a lista some de Listas e a tarefa some de Hoje e de Próximos.
- [ ] 8.6 Na seção "Arquivadas", reativar: tudo volta.
- [ ] 8.7 Excluir uma lista com tarefas: o app pergunta se as tarefas vão para a Caixa de entrada ou são excluídas junto. Testar as duas opções.
- [ ] 8.8 A Caixa de entrada não aparece entre as listas que podem ser renomeadas ou excluídas (ela fica fixa na aba Entrada).

## 9. Configurações (H03, H17)

- [ ] 9.1 Na engrenagem da tela Hoje, trocar nome e cor: Hoje mostra o novo nome.
- [ ] 9.2 Trocar o tema e o efeito vidro: a mudança aparece na hora e continua depois de fechar o app.
- [ ] 9.3 "Apagar todos os dados" só confirma digitando APAGAR.
- [ ] 9.4 Depois de apagar: o app volta ao primeiro uso, sem tarefas, listas extras, etiquetas, nome nem cor.

## 10. Sem internet e persistência (H01)

- [ ] 10.1 Com o celular em **modo avião**: criar, editar, concluir e excluir tarefas funciona normalmente.
- [ ] 10.2 Tirar o app da memória (apps recentes → arrastar) e abrir: tudo continua lá.
- [ ] 10.3 Reiniciar o celular e abrir: tudo continua lá.
- [ ] 10.4 Em Configurações do Android → Apps → OrdoIA → Permissões: o app não pede nenhuma permissão.

## 11. Geral

- [ ] 11.1 Girar o celular em qualquer tela: nada se perde e nada trava.
- [ ] 11.2 Botão voltar do Android: volta para a tela anterior e, em Hoje, sai do app.
- [ ] 11.3 Fonte do sistema no maior tamanho: os textos continuam legíveis e os botões tocáveis.
- [ ] 11.4 Com o leitor de tela (TalkBack) ligado, os botões de ícone (+, concluir, adiar, voltar) são lidos com um nome.
- [ ] 11.5 Em nenhum momento o app fechou sozinho.

## Resultado

- Itens OK: ___ de ___
- Bugs abertos: #___, #___
- Observações:
