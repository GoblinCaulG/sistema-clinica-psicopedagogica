-- =====================================================================
-- Script completo do banco clinica_db (PostgreSQL)
-- 1) No pgAdmin ou no psql, crie o banco:   CREATE DATABASE clinica_db;
-- 2) Conecte no clinica_db e rode este arquivo inteiro.
-- (O sistema também cria tudo sozinho ao iniciar, pelo schema.sql e data.sql.)
-- =====================================================================

-- =====================================================================
-- Banco de Dados (PostgreSQL) - clinica_db
-- Gerado a partir do Diagrama de Classes (pacote modelo, estereótipo «entidade»)
-- 12 tabelas: responsavel, funcionario, crianca, agendamento, sessao,
-- modelo_relatorio, relatorio_evolucao, jogo_digital, sessao_jogo,
-- contrato, pagamento, notificacao
--
-- Pessoa (abstrata) não vira tabela: seus atributos (id, nome, cpf, telefone,
-- email, login, senha) estão em responsavel e funcionario.
-- Secretaria, Psicopedagoga e Financeiro ficam em funcionario, separados por cargo.
-- =====================================================================

-- Responsavel (extends Pessoa)
CREATE TABLE IF NOT EXISTS responsavel (
    id          SERIAL PRIMARY KEY,
    nome        VARCHAR(120) NOT NULL,
    cpf         VARCHAR(14) UNIQUE,              -- «dadoSensivel»
    telefone    VARCHAR(20),
    email       VARCHAR(120),
    login       VARCHAR(60)  NOT NULL UNIQUE,
    senha       VARCHAR(100) NOT NULL,           -- BCrypt (RNF01)
    parentesco  VARCHAR(40),
    endereco    VARCHAR(200)
);

-- Funcionario (abstrata, extends Pessoa) -> Secretaria, Psicopedagoga, Financeiro
CREATE TABLE IF NOT EXISTS funcionario (
    id                     SERIAL PRIMARY KEY,
    nome                   VARCHAR(120) NOT NULL,
    cpf                    VARCHAR(14) UNIQUE,   -- «dadoSensivel»
    telefone               VARCHAR(20),
    email                  VARCHAR(120),
    login                  VARCHAR(60)  NOT NULL UNIQUE,
    senha                  VARCHAR(100) NOT NULL,
    cargo                  VARCHAR(20)  NOT NULL
                           CHECK (cargo IN ('SECRETARIA', 'PSICOPEDAGOGA', 'FINANCEIRO')),
    registro_profissional  VARCHAR(40)           -- só Psicopedagoga
);

-- Crianca  (Responsavel 1 --responde por-- 1..* Crianca)
CREATE TABLE IF NOT EXISTS crianca (
    id               SERIAL PRIMARY KEY,
    nome             VARCHAR(120) NOT NULL,
    data_nascimento  DATE,
    diagnostico      TEXT,                       -- «dadoSensivel»
    observacoes      TEXT,
    id_responsavel   INT NOT NULL REFERENCES responsavel(id)
);

-- Agendamento  (Crianca 1 --possui-- 0..* Agendamento ; Secretaria 0..1 --registra-- 0..*)
-- id_secretaria fica vazio enquanto o agendamento está SOLICITADO pelo responsável
CREATE TABLE IF NOT EXISTS agendamento (
    id             SERIAL PRIMARY KEY,
    data_hora      TIMESTAMP NOT NULL,
    status         VARCHAR(20) NOT NULL
                   CHECK (status IN ('SOLICITADO', 'HORARIO_PROPOSTO', 'AGENDADO', 'CONFIRMADO', 'CANCELADO')),
    id_crianca     INT NOT NULL REFERENCES crianca(id),
    id_secretaria  INT REFERENCES funcionario(id)
);

-- Sessao  (Agendamento 1 --origina-- 0..1 Sessao ; Psicopedagoga 1 --conduz-- 0..*)
CREATE TABLE IF NOT EXISTS sessao (
    id                 SERIAL PRIMARY KEY,
    data_hora          TIMESTAMP NOT NULL,
    duracao_min        INT,
    status             VARCHAR(20) NOT NULL CHECK (status IN ('EM_ANDAMENTO', 'ENCERRADA')),
    id_agendamento     INT NOT NULL UNIQUE REFERENCES agendamento(id),
    id_psicopedagoga   INT NOT NULL REFERENCES funcionario(id)
);

-- ModeloRelatorio
CREATE TABLE IF NOT EXISTS modelo_relatorio (
    id      SERIAL PRIMARY KEY,
    nome    VARCHAR(120) NOT NULL,
    campos  TEXT NOT NULL                        -- campos separados por ";"
);

-- RelatorioEvolucao  (Sessao 1 <>--produz-- 1 ; ModeloRelatorio 1 --padroniza-- 0..*)
CREATE TABLE IF NOT EXISTS relatorio_evolucao (
    id                 SERIAL PRIMARY KEY,
    data_criacao       TIMESTAMP NOT NULL,
    conteudo           TEXT,
    status             VARCHAR(20) NOT NULL
                       CHECK (status IN ('NAO_INICIADO', 'EM_ELABORACAO', 'FINALIZADO', 'DISPONIVEL', 'VISUALIZADO')),
    data_visualizacao  TIMESTAMP,
    id_sessao          INT NOT NULL UNIQUE REFERENCES sessao(id) ON DELETE CASCADE,
    id_modelo          INT NOT NULL REFERENCES modelo_relatorio(id)
);

-- JogoDigital
CREATE TABLE IF NOT EXISTS jogo_digital (
    id                     SERIAL PRIMARY KEY,
    nome                   VARCHAR(120) NOT NULL,
    habilidade_trabalhada  VARCHAR(120),
    faixa_etaria           VARCHAR(60)
);

-- SessaoJogo  (classe de associação Sessao 0..* -- 0..* JogoDigital)
CREATE TABLE IF NOT EXISTS sessao_jogo (
    id              SERIAL PRIMARY KEY,
    resultado       TEXT,
    data_aplicacao  TIMESTAMP NOT NULL,
    id_sessao       INT NOT NULL REFERENCES sessao(id) ON DELETE CASCADE,
    id_jogo         INT NOT NULL REFERENCES jogo_digital(id)
);

-- Contrato  (Responsavel 1 --assina-- 0..* ; Crianca 1 --refere-se a-- 0..*)
CREATE TABLE IF NOT EXISTS contrato (
    id              SERIAL PRIMARY KEY,
    data_emissao    DATE NOT NULL,
    valor_mensal    NUMERIC(10, 2) NOT NULL,
    aceito          BOOLEAN NOT NULL DEFAULT FALSE,
    status          VARCHAR(20) NOT NULL CHECK (status IN ('PENDENTE', 'ATIVO', 'ENCERRADO')),
    id_responsavel  INT NOT NULL REFERENCES responsavel(id),
    id_crianca      INT NOT NULL REFERENCES crianca(id)
);

-- Pagamento  (Contrato 1 <>--cobra-- 0..* (composição) ; Financeiro 0..1 --valida-- 0..*)
CREATE TABLE IF NOT EXISTS pagamento (
    id               SERIAL PRIMARY KEY,
    valor            NUMERIC(10, 2) NOT NULL,
    data_vencimento  DATE NOT NULL,
    data_pagamento   DATE,
    status           VARCHAR(20) NOT NULL
                     CHECK (status IN ('PENDENTE', 'PAGO', 'NAO_CONFIRMADO', 'CONFIRMADO')),
    forma_pagamento  VARCHAR(20),
    id_contrato      INT NOT NULL REFERENCES contrato(id) ON DELETE CASCADE,
    id_financeiro    INT REFERENCES funcionario(id)
);

-- Notificacao  (Responsavel 1 --recebe-- 0..*)
CREATE TABLE IF NOT EXISTS notificacao (
    id              SERIAL PRIMARY KEY,
    mensagem        TEXT NOT NULL,
    data_envio      TIMESTAMP,
    lida            BOOLEAN NOT NULL DEFAULT FALSE,
    tipo            VARCHAR(30) NOT NULL,
    id_responsavel  INT NOT NULL REFERENCES responsavel(id)
);

-- =====================================================================
-- Dados iniciais do clinica_db
-- Reproduz o cenário do Diagrama de Objetos (maria, lucas, contrato01,
-- pag01, ag01, sessao01, ana, jogo01, rel01, modelo01) e cadastra os
-- funcionários da clínica. Senha de todos os usuários de exemplo: 123456
-- O script é idempotente (ON CONFLICT DO NOTHING).
-- =====================================================================

-- Funcionários (Secretaria, Psicopedagoga "ana", Financeiro)
INSERT INTO funcionario (id, nome, cpf, telefone, email, login, senha, cargo, registro_profissional) VALUES
 (1, 'Juliana Martins', '111.111.111-11', '(34) 99999-0001', 'secretaria@clinica.com', 'secretaria',
  '$2a$10$tzZ3p6qDO2s.h3YM8ovhYeHS/SOJRtnh33kepZ96m.WLLd768Kuwe', 'SECRETARIA', NULL),
 (2, 'Ana Lima', '222.222.222-22', '(34) 99999-0002', 'ana@clinica.com', 'ana',
  '$2a$10$tzZ3p6qDO2s.h3YM8ovhYeHS/SOJRtnh33kepZ96m.WLLd768Kuwe', 'PSICOPEDAGOGA', 'ABPp 1234'),
 (3, 'Roberto Alves', '333.333.333-33', '(34) 99999-0003', 'financeiro@clinica.com', 'financeiro',
  '$2a$10$tzZ3p6qDO2s.h3YM8ovhYeHS/SOJRtnh33kepZ96m.WLLd768Kuwe', 'FINANCEIRO', NULL)
ON CONFLICT (id) DO NOTHING;

-- maria : Responsavel
INSERT INTO responsavel (id, nome, cpf, telefone, email, login, senha, parentesco, endereco) VALUES
 (1, 'Maria Souza', '444.444.444-44', '(34) 98888-1234', 'maria@email.com', 'maria',
  '$2a$10$tzZ3p6qDO2s.h3YM8ovhYeHS/SOJRtnh33kepZ96m.WLLd768Kuwe', 'Mãe', 'Rua das Flores, 100 - Patrocínio/MG')
ON CONFLICT (id) DO NOTHING;

-- lucas : Crianca
INSERT INTO crianca (id, nome, data_nascimento, diagnostico, observacoes, id_responsavel) VALUES
 (1, 'Lucas', '2019-05-10', 'TEA', 'Gosta de cores e de jogos de encaixe.', 1)
ON CONFLICT (id) DO NOTHING;

-- modelo01 : ModeloRelatorio
INSERT INTO modelo_relatorio (id, nome, campos) VALUES
 (1, 'Modelo Padrão TEA',
  'Comportamento e regulação emocional;Atenção e concentração;Comunicação e interação social;Jogos digitais aplicados;Jogos físicos aplicados;Evolução observada;Orientações para a família')
ON CONFLICT (id) DO NOTHING;

-- Catálogo de jogos digitais (jogo01 = Memória das Cores)
INSERT INTO jogo_digital (id, nome, habilidade_trabalhada, faixa_etaria) VALUES
 (1, 'Memória das Cores', 'Atenção', '4 a 10 anos'),
 (2, 'Sequência de Formas', 'Memória e raciocínio lógico', '5 a 12 anos'),
 (3, 'Emoções', 'Reconhecimento de emoções', '4 a 10 anos')
ON CONFLICT (id) DO NOTHING;

-- contrato01 : Contrato (ATIVO, aceito = true, valorMensal = 450.00)
INSERT INTO contrato (id, data_emissao, valor_mensal, aceito, status, id_responsavel, id_crianca) VALUES
 (1, '2026-10-01', 450.00, TRUE, 'ATIVO', 1, 1)
ON CONFLICT (id) DO NOTHING;

-- pag01 : Pagamento (CONFIRMADO, PIX)
INSERT INTO pagamento (id, valor, data_vencimento, data_pagamento, status, forma_pagamento, id_contrato, id_financeiro) VALUES
 (1, 450.00, '2026-10-10', '2026-10-08', 'CONFIRMADO', 'PIX', 1, 3)
ON CONFLICT (id) DO NOTHING;

-- ag01 : Agendamento (14/10/2026 14:00, CONFIRMADO)
INSERT INTO agendamento (id, data_hora, status, id_crianca, id_secretaria) VALUES
 (1, '2026-10-14 14:00:00', 'CONFIRMADO', 1, 1)
ON CONFLICT (id) DO NOTHING;

-- sessao01 : Sessao (ENCERRADA, 50 min, conduzida por ana)
INSERT INTO sessao (id, data_hora, duracao_min, status, id_agendamento, id_psicopedagoga) VALUES
 (1, '2026-10-14 14:00:00', 50, 'ENCERRADA', 1, 2)
ON CONFLICT (id) DO NOTHING;

-- jogo01 aplicado na sessao01
INSERT INTO sessao_jogo (id, resultado, data_aplicacao, id_sessao, id_jogo) VALUES
 (1, '6 pares encontrados em 9 tentativas (2 min 10 s)', '2026-10-14 14:15:00', 1, 1)
ON CONFLICT (id) DO NOTHING;

-- rel01 : RelatorioEvolucao (DISPONIVEL, padronizado pelo modelo01)
INSERT INTO relatorio_evolucao (id, data_criacao, conteudo, status, data_visualizacao, id_sessao, id_modelo) VALUES
 (1, '2026-10-14 15:00:00',
  E'### Comportamento e regulação emocional\nChegou tranquilo e aceitou bem as transições entre as atividades.\n\n### Atenção e concentração\nManteve a atenção por cerca de 10 minutos em cada atividade.\n\n### Comunicação e interação social\nNomeou as cores em voz alta e pediu ajuda quando precisou.\n\n### Jogos digitais aplicados\nMemória das Cores: 6 pares encontrados em 9 tentativas.\n\n### Jogos físicos aplicados\nQuebra-cabeça de 12 peças e blocos de encaixe por cor.\n\n### Evolução observada\nMenos tentativas para formar os pares em relação à semana anterior.\n\n### Orientações para a família\nBrincar de separar objetos por cor em casa, 10 minutos por dia.\n\n',
  'DISPONIVEL', NULL, 1, 1)
ON CONFLICT (id) DO NOTHING;

-- Notificação enviada a maria quando o rel01 ficou disponível
INSERT INTO notificacao (id, mensagem, data_envio, lida, tipo, id_responsavel) VALUES
 (1, 'O relatório de evolução de Lucas da sessão de 14/10/2026 está disponível no sistema.', '2026-10-14 15:00:30', FALSE, 'RELATORIO', 1)
ON CONFLICT (id) DO NOTHING;

-- Ajusta as sequências para os próximos cadastros
SELECT setval('funcionario_id_seq',        (SELECT MAX(id) FROM funcionario));
SELECT setval('responsavel_id_seq',        (SELECT MAX(id) FROM responsavel));
SELECT setval('crianca_id_seq',            (SELECT MAX(id) FROM crianca));
SELECT setval('modelo_relatorio_id_seq',   (SELECT MAX(id) FROM modelo_relatorio));
SELECT setval('jogo_digital_id_seq',       (SELECT MAX(id) FROM jogo_digital));
SELECT setval('contrato_id_seq',           (SELECT MAX(id) FROM contrato));
SELECT setval('pagamento_id_seq',          (SELECT MAX(id) FROM pagamento));
SELECT setval('agendamento_id_seq',        (SELECT MAX(id) FROM agendamento));
SELECT setval('sessao_id_seq',             (SELECT MAX(id) FROM sessao));
SELECT setval('sessao_jogo_id_seq',        (SELECT MAX(id) FROM sessao_jogo));
SELECT setval('relatorio_evolucao_id_seq', (SELECT MAX(id) FROM relatorio_evolucao));
SELECT setval('notificacao_id_seq',        (SELECT MAX(id) FROM notificacao));
