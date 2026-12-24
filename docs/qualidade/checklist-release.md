# Checklist de release

Copie esta lista para a issue da versão (por exemplo "Release v0.1.0") e marque item a item.

## Qualidade (A6)

- [ ] CI verde no último commit da `main` (lint, testes de unidade e de interface, APK)
- [ ] Roteiro do celular executado com o APK desse commit
- [ ] Nenhum bug **Crítico** aberto; bugs **Altos** decididos pelo Jorge
- [ ] Todas as histórias da versão com critério de aceite conferido
- [ ] Relatório de testes da versão escrito e aprovado

## Versão (A7)

- [ ] `versionCode` aumentado e `versionName` igual à versão (ex.: `0.1.0`)
- [ ] APK de release assinado com a chave guardada como segredo no GitHub
- [ ] Notas de versão escritas a partir dos commits
- [ ] README atualizado (estado do projeto, como instalar)
- [ ] Tag `vX.Y.Z` e release publicados no GitHub Releases
- [ ] Jorge instalou pelo GitHub Releases e o app abriu com os dados de antes
