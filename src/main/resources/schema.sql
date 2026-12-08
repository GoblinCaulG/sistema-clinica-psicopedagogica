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
