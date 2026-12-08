package org.delcom.ifs25003springbootdefectwise.domain.port;

import java.util.function.Supplier;

public interface TransactionManager {
    <T> T executeInTransaction(Supplier<T> action);
}
