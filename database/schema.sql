BEGIN;

CREATE TABLE IF NOT EXISTS configuracao_usuario (
    id_configuracao SERIAL PRIMARY KEY,
    volume_beep     SMALLINT NOT NULL,
    volume_voz      SMALLINT NOT NULL,
    rastreador_ativo BOOLEAN NOT NULL
);

CREATE TABLE IF NOT EXISTS atalho_global (
    id_atalho          SERIAL PRIMARY KEY,
    id_configuracao    INTEGER NOT NULL,
    acao               VARCHAR(30) NOT NULL,
    tecla_modificadora VARCHAR(10) NOT NULL,
    tecla_acao         VARCHAR(10) NOT NULL,
    CONSTRAINT fk_atalho_configuracao
        FOREIGN KEY (id_configuracao)
        REFERENCES configuracao_usuario (id_configuracao)
        ON UPDATE CASCADE
        ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_atalho_global_configuracao
    ON atalho_global (id_configuracao);

CREATE TABLE IF NOT EXISTS tipo_elemento_interface (
    id_tipo_elemento     SERIAL PRIMARY KEY,
    nome                 VARCHAR(30) NOT NULL,
    arquivo_audio_efeito VARCHAR(255)
);

COMMIT;
