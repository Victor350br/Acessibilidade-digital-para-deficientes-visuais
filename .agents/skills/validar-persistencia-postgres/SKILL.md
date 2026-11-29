---
name: validar-persistencia-postgres
description: Diagnostica JDBC e valida gravação, reabertura e modo em memória do assistente com PostgreSQL local.
---

1. Confirme porta e processo em escuta. Teste o banco usando a classe ConnectionCheck, com as variáveis do processo ou o arquivo pgpass do usuário. Preserve o valor padrão `localhost:5434/acessibilidade_db`. Registre conexão recusada, erro de autenticação e tabela ausente como resultados distintos.
2. Verifique as três tabelas de `database/schema.sql`. Para rodar `.\mvnw.cmd "-Dteste.postgres=true" test`, use um banco vazio e descartável cujo nome comece por `acessibilidade_teste_`, com o esquema aplicado.
3. Para validar o percurso real, altere o volume dos sinais e a letra pela janela, feche e reabra o programa e confira os valores recuperados. Verifique que o atalho vem da ação `alternar_assistencia`, mesmo quando há outras linhas.
4. Em uma sessão separada sem banco, confirme que a janela abre, a assistência pode ser usada e o aviso explica a duração da preferência. Registre a instância testada e a diferença entre evidência JDBC e evidência na interface. Mantenha credenciais fora de comandos versionados e relatórios.
