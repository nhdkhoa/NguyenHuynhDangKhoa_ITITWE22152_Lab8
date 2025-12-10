package com.example.customerapi.service;

import com.example.customerapi.dto.CustomerRequestDTO;
import com.example.customerapi.dto.CustomerResponseDTO;
import com.example.customerapi.dto.CustomerUpdateDTO;
import org.springframework.data.domain.Page;

import java.util.List;

public interface CustomerService {

    // Pagination + sorting (Exercise 6)
    Page<CustomerResponseDTO> getAllCustomers(int page, int size, String sortBy, String sortDir);

    // Optional: simple list (nếu cần dùng ở chỗ khác)
    List<CustomerResponseDTO> getAllCustomers();

    // Search & filter (Exercise 5)
    List<CustomerResponseDTO> searchCustomers(String keyword);

    List<CustomerResponseDTO> getCustomersByStatus(String status);

    List<CustomerResponseDTO> advancedSearch(String name, String email, String status);

    // CRUD cơ bản (Part A)
    CustomerResponseDTO getCustomerById(Long id);

    CustomerResponseDTO createCustomer(CustomerRequestDTO requestDTO);

    CustomerResponseDTO updateCustomer(Long id, CustomerRequestDTO requestDTO);

    // PATCH partial update (Exercise 7)
    CustomerResponseDTO partialUpdateCustomer(Long id, CustomerUpdateDTO updateDTO);

    void deleteCustomer(Long id);
}
