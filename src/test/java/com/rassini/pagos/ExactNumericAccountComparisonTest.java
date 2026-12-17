package com.rassini.pagos;

import com.rassini.pagos.entity.Supplier;
import com.rassini.pagos.exception.BusinessExceptionCode;
import com.rassini.pagos.repository.SupplierRepository;
import com.rassini.pagos.service.impl.FileLoaderServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
class ExactNumericAccountComparisonTest {

    @Autowired
    private SupplierRepository supplierRepository;

    private FileLoaderServiceImpl fileLoaderService;

    @BeforeEach
    void setUp() {
        supplierRepository.deleteAll();
        fileLoaderService = new FileLoaderServiceImpl(null, supplierRepository, null, null, null, null);
    }

    @Test
    @DisplayName("1. Cuenta numérica completa no se recorta a 8 dígitos y conserva ceros a la izquierda")
    void testFullNumericAccountNotTruncated() {
        assertEquals("1234567890", fileLoaderService.obtenerUltimos8DigitosCuenta("1234567890"));
        assertEquals("0012345678", fileLoaderService.obtenerUltimos8DigitosCuenta("  0012345678  "));
        assertEquals("DE94660501010108365131", fileLoaderService.obtenerUltimos8DigitosCuenta("DE94660501010108365131"));
    }

    @Test
    @DisplayName("2. Cuenta numérica idéntica coincide al 100% en BD")
    void testExactNumericAccountMatches() {
        saveSupplier("60004001", "0111", "1234567890");

        Supplier found = fileLoaderService.obtenerSupplierPadrePorCuenta("60004001", "0111", "1234567890");
        assertNotNull(found);
        assertEquals("1234567890", found.getAccountNumber());
    }

    @Test
    @DisplayName("3. Cuenta numérica con diferente longitud (prefijo/sufijo) NO coincide")
    void testDifferentLengthDoesNotMatch() {
        saveSupplier("60004001", "0111", "1234567890");

        assertThrows(BusinessExceptionCode.class,
                () -> fileLoaderService.obtenerSupplierPadrePorCuenta("60004001", "0111", "123456789"));
        assertThrows(BusinessExceptionCode.class,
                () -> fileLoaderService.obtenerSupplierPadrePorCuenta("60004001", "0111", "12345678901"));
        assertThrows(BusinessExceptionCode.class,
                () -> fileLoaderService.obtenerSupplierPadrePorCuenta("60004001", "0111", "34567890"));
    }

    @Test
    @DisplayName("4. Cuenta numérica con diferentes dígitos NO coincide")
    void testDifferentDigitsDoesNotMatch() {
        saveSupplier("60004001", "0111", "1234567890");

        assertThrows(BusinessExceptionCode.class,
                () -> fileLoaderService.obtenerSupplierPadrePorCuenta("60004001", "0111", "1234567899"));
    }

    @Test
    @DisplayName("5. Cuenta numérica con ceros a la izquierda exige coincidencia exacta")
    void testLeadingZerosExactMatch() {
        saveSupplier("60004002", "0111", "0012345678");

        assertThrows(BusinessExceptionCode.class,
                () -> fileLoaderService.obtenerSupplierPadrePorCuenta("60004002", "0111", "12345678"));

        Supplier found = fileLoaderService.obtenerSupplierPadrePorCuenta("60004002", "0111", "0012345678");
        assertNotNull(found);
        assertEquals("0012345678", found.getAccountNumber());
    }

    @Test
    @DisplayName("6. Cuenta numérica deshabilitada con asterisco (*) en BD NO coincide con cuenta sin asterisco")
    void testDisabledNumericAccountWithAsteriskDoesNotMatch() {
        saveSupplier("60004003", "0111", "1234567890*");

        BusinessExceptionCode ex = assertThrows(BusinessExceptionCode.class,
                () -> fileLoaderService.obtenerSupplierPadrePorCuenta("60004003", "0111", "1234567890"));
        assertEquals("ERR030", ex.getCodigo());
    }

    @Test
    @DisplayName("7. Cuenta IBAN conserva su comportamiento original de izquierda a derecha")
    void testIbanPreservesLeftToRightBehavior() {
        saveSupplier("60003025", "1000", "DE94660501010108365131");

        Supplier found = fileLoaderService.obtenerSupplierPadrePorCuenta("60003025", "1000", "DE94660501010108365131");
        assertNotNull(found);
        assertEquals("DE94660501010108365131", found.getAccountNumber());
    }

    private void saveSupplier(String erpIdQad, String bu, String accountNumber) {
        Supplier s = new Supplier();
        s.setErpIdQad(erpIdQad);
        s.setBusinessUnitCode(bu);
        s.setAccountNumber(accountNumber);
        s.setSupplierName("PROVEEDOR TEST");
        supplierRepository.saveAndFlush(s);
    }
}
