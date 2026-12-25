# OrdoIA

App Android de tarefas pessoais, offline, com IA chegando nas próximas fases. Feito em Kotlin com Jetpack Compose e Room.

> Estado: em preparação (Fase 1, rumo à v0.1.0).

## Como rodar

1. Instale o [Android Studio](https://developer.android.com/studio) (versão estável mais recente).
2. Clone o repositório e abra a pasta no Android Studio.
3. Espere o Gradle sincronizar e rode o app (`Run ▶`) num emulador ou no celular com depuração USB ligada.

Pela linha de comando:

```bash
./gradlew assembleDebug        # gera app/build/outputs/apk/debug/app-debug.apk
./gradlew lintDebug            # análise estática
./gradlew testDebugUnitTest    # testes de unidade
```

## APK de cada build

Todo pull request e todo push na `main` rodam o [CI](.github/workflows/ci.yml). O APK de debug fica em **Actions → execução → Artifacts → `ordoia-debug-...`**. Baixe o zip, extraia o `.apk` e instale no celular (permita "instalar apps desconhecidos" para o navegador ou gerenciador de arquivos).

As [verificações de segurança](.github/workflows/seguranca.yml) rodam junto e também toda segunda-feira: Gitleaks (senhas), OSV-Scanner (bibliotecas), zizmor (configuração do CI) e mobsfscan (código).

## Como trabalhamos

- Uma issue por história, com critério de aceite e caso de uso de origem.
- Uma branch por issue a partir da `main`; a `main` só recebe código por pull request.
- Todo PR passa no CI e só entra com o merge feito pelo Jorge.
- Commits no padrão [Conventional Commits](https://www.conventionalcommits.org/pt-br/).
- Decisões técnicas registradas em [`docs/decisoes`](docs/decisoes).
- Plano de testes, roteiro no celular e registro de bugs em [`docs/qualidade`](docs/qualidade).

## Licença

[Apache 2.0](LICENSE).

A fonte Roboto Flex, incluída em `app/src/main/res/font/`, é distribuída sob a SIL Open Font License 1.1 ([licenses/RobotoFlex-OFL.txt](licenses/RobotoFlex-OFL.txt)). Os ícones Material Symbols vêm da biblioteca `material-icons-extended`, sob Apache 2.0.
