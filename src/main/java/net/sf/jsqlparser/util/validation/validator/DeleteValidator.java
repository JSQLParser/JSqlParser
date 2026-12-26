/*-
 * #%L
 * JSQLParser library
 * %%
 * Copyright (C) 2004 - 2019 JSQLParser
 * %%
 * Dual licensed under GNU LGPL 2.1 or Apache License 2.0
 * #L%
 */
package net.sf.jsqlparser.util.validation.validator;

import net.sf.jsqlparser.parser.feature.Feature;
import net.sf.jsqlparser.statement.delete.Delete;
import net.sf.jsqlparser.statement.select.OptionHint;
import net.sf.jsqlparser.util.validation.ValidationCapability;

/**
 * @author gitmotte
 */
public class DeleteValidator extends AbstractValidator<Delete> {


    @Override
    public void validate(Delete delete) {
        for (ValidationCapability c : getCapabilities()) {
            validateFeature(c, Feature.delete);

            validateOptionalFeature(c, delete.getTables(), Feature.deleteTables);
            validateOptionalFeature(c, delete.getJoins(), Feature.deleteJoin);
            validateOptionalFeature(c, delete.getTop(), Feature.top);
            validateOptionalFeature(c, delete.getLimit(), Feature.deleteLimit);
            validateOptionalFeature(c, delete.getOrderByElements(), Feature.deleteOrderBy);
            validateOptionalFeature(c, delete.getReturningClause(),
                    Feature.deleteReturningExpressionList);
        }

        validateOptionalWithItems(delete.getWithItemsList());

        SelectValidator v = getValidator(SelectValidator.class);
        delete.getTable().accept(v, null);

        if (isNotEmpty(delete.getTables())) {
            delete.getTables().forEach(t -> t.accept(v, null));
        }

        validateOptionalForPortionClause(delete.getForPortionClause());
        validateOptionalExpression(delete.getWhere());
        validateOptionalOrderByElements(delete.getOrderByElements());

        v.validateOptionalJoins(delete.getJoins());
        v.validateOptionalJoins(delete.getUsingJoins());

        validateOptional(delete.getTop(), top -> validateOptionalExpression(top.getExpression()));

        if (delete.getLimit() != null) {
            getValidator(LimitValidator.class).validate(delete.getLimit());
        }

        if (delete.getOption() != null) {
            for (OptionHint optionHint : delete.getOption().getOptionHints()) {
                validateOptionalExpression(optionHint.getValue());
                if (optionHint.getParameters() != null) {
                    optionHint.getParameters().forEach(this::validateOptionalExpression);
                }
            }
        }

        if (delete.getReturningClause() != null) {
            delete.getReturningClause().forEach(c -> c.accept(v, null));
        }

    }

}
