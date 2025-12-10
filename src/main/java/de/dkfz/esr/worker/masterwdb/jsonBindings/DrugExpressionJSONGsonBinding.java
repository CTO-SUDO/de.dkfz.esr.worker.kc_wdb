package de.dkfz.esr.worker.masterwdb.jsonBindings;

/*-
 * #%L
 * KC WDB Worker
 * %%
 * Copyright (C) 2022 Deutsches Krebsforschungszentrum and other contributors, https://www.dkfz.de/
 * %%
 * SPDX-FileCopyrightText: 2022 Deutsches Krebsforschungszentrum and other contributors, https://www.dkfz.de/
 * SPDX-License-Identifier: MIT License
 *
 * For more Details see LICENSE.txt
 * #L%
 */

import de.dkfz.esr.json_library.GsonHelper;
import de.dkfz.esr.kc_dto.expressionbuilder.DrugExpressionLevel1;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.sql.Types;
import java.util.Objects;
import org.jooq.Binding;
import org.jooq.BindingGetResultSetContext;
import org.jooq.BindingGetSQLInputContext;
import org.jooq.BindingGetStatementContext;
import org.jooq.BindingRegisterContext;
import org.jooq.BindingSQLContext;
import org.jooq.BindingSetSQLOutputContext;
import org.jooq.BindingSetStatementContext;
import org.jooq.Converter;
import org.jooq.JSON;
import org.jooq.conf.ParamType;
import org.jooq.impl.DSL;

public class DrugExpressionJSONGsonBinding implements Binding<JSON, DrugExpressionLevel1> {

	@Override
	public Converter<JSON, DrugExpressionLevel1> converter() {
		return new Converter<JSON, DrugExpressionLevel1>() {
			@Override
			public DrugExpressionLevel1 from(JSON t) {
				return t == null ? null : GsonHelper
						.get().getNewGson().fromJson("" + t, DrugExpressionLevel1.class);
			}

			@Override
			public JSON to(DrugExpressionLevel1 u) {
				return u == null ? null : JSON.valueOf(u.toJSON());
			}

			@Override
			public Class<JSON> fromType() {
				return JSON.class;
			}

			@Override
			public Class<DrugExpressionLevel1> toType() {
				return DrugExpressionLevel1.class;
			}
		};
	}

	// Rending a bind variable for the binding context's value and casting it to the json type
	@Override
	public void sql(BindingSQLContext<DrugExpressionLevel1> ctx) throws SQLException {
		// Depending on how you generate your SQL, you may need to explicitly distinguish
		// between jOOQ generating bind variables or inlined literals.
		if (ctx.render().paramType() == ParamType.INLINED) {
			ctx.render().visit(DSL.inline(ctx.convert(converter()).value())).sql("::json");
		} else {
			ctx.render().sql("?::json");
		}
	}

	// Registering VARCHAR types for JDBC CallableStatement OUT parameters
	@Override
	public void register(BindingRegisterContext<DrugExpressionLevel1> ctx) throws SQLException {
		ctx.statement().registerOutParameter(ctx.index(), Types.VARCHAR);
	}

	// Converting the O to a String value and setting that on a JDBC PreparedStatement
	@Override
	public void set(BindingSetStatementContext<DrugExpressionLevel1> ctx) throws SQLException {
		ctx.statement()
				.setString(ctx.index(), Objects.toString(ctx.convert(converter()).value(), null));
	}

	// Getting a String value from a JDBC ResultSet and converting that to a O
	@Override
	public void get(BindingGetResultSetContext<DrugExpressionLevel1> ctx) throws SQLException {
		ctx.convert(converter()).value(JSON.valueOf(ctx.resultSet().getString(ctx.index())));
	}

	// Getting a String value from a JDBC CallableStatement and converting that to a O
	@Override
	public void get(BindingGetStatementContext<DrugExpressionLevel1> ctx) throws SQLException {
		ctx.convert(converter()).value(JSON.valueOf(ctx.statement().getString(ctx.index())));
	}

	@Override
	public void set(BindingSetSQLOutputContext<DrugExpressionLevel1> ctx) throws SQLException {
		throw new SQLFeatureNotSupportedException();
	}

	@Override
	public void get(BindingGetSQLInputContext<DrugExpressionLevel1> ctx) throws SQLException {
		throw new SQLFeatureNotSupportedException();
	}
}
