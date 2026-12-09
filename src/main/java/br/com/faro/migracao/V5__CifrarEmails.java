package br.com.faro.migracao;

import br.com.faro.seguranca.CifraEmail;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Cifra os e-mails que já estavam no banco em texto puro e preenche os índices cegos.
 * Roda uma única vez (o Flyway registra a versão 5), logo depois do V4 criar as colunas.
 * O Spring Boot entrega este bean ao Flyway automaticamente.
 */
@Component
public class V5__CifrarEmails extends BaseJavaMigration {
    private static final Logger log = LoggerFactory.getLogger(V5__CifrarEmails.class);

    private final CifraEmail cifra;

    public V5__CifrarEmails(CifraEmail cifra) {
        this.cifra = cifra;
    }

    @Override
    public void migrate(Context context) throws Exception {
        Connection con = context.getConnection();
        int total = cifrar(con, "usuario", "email", "email_hash")
                + cifrar(con, "relato", "contato", "contato_hash")
                + cifrar(con, "notificacao", "contato", "contato_hash");
        if (total > 0) log.info("{} e-mail(s) já cadastrados foram cifrados no banco.", total);
    }

    private int cifrar(Connection con, String tabela, String coluna, String colunaHash) throws SQLException {
        int n = 0;
        try (Statement ler = con.createStatement();
             ResultSet rs = ler.executeQuery("SELECT id, " + coluna + " FROM " + tabela);
             PreparedStatement gravar = con.prepareStatement(
                     "UPDATE " + tabela + " SET " + coluna + " = ?, " + colunaHash + " = ? WHERE id = ?")) {
            while (rs.next()) {
                long id = rs.getLong(1);
                String valor = rs.getString(2);
                String texto = cifra.decifrar(valor);
                gravar.setString(1, cifra.cifrar(texto));
                gravar.setString(2, cifra.indice(texto));
                gravar.setLong(3, id);
                gravar.addBatch();
                if (++n % 500 == 0) gravar.executeBatch();
            }
            gravar.executeBatch();
        }
        return n;
    }
}
