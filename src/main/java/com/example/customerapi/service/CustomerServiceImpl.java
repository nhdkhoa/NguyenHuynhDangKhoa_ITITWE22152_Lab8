package com.example.customerapi.service;

import com.example.customerapi.dto.CustomerRequestDTO;
import com.example.customerapi.dto.CustomerResponseDTO;
import com.example.customerapi.dto.CustomerUpdateDTO;
import com.example.customerapi.entity.Customer;
import com.example.customerapi.entity.CustomerStatus;
import com.example.customerapi.exception.DuplicateResourceException;
import com.example.customerapi.exception.ResourceNotFoundException;
import com.example.customerapi.repository.CustomerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
@Transactional
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;

    @Autowired
    public CustomerServiceImpl(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    // ----------------- GET ALL + PAGINATION + SORTING (Exercise 6) -----------------

    @Override
    public Page<CustomerResponseDTO> getAllCustomers(int page, int size, String sortBy, String sortDir) {
        if (sortBy == null || sortBy.isBlank()) {
            sortBy = "id";
        }

        Sort sort = sortDir != null && sortDir.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<Customer> customerPage = customerRepository.findAll(pageable);

        // map entity -> DTO trong Page
        return customerPage.map(this::convertToResponseDTO);
    }

    @Override
    public List<CustomerResponseDTO> getAllCustomers() {
        return customerRepository.findAll()
                .stream()
                .map(this::convertToResponseDTO)
                .collect(Collectors.toList());
    }

    // ----------------- SEARCH & FILTER (Exercise 5) -----------------

    @Override
    public List<CustomerResponseDTO> searchCustomers(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAllCustomers();
        }

        List<Customer> customers = customerRepository.searchCustomers(keyword.trim());
        return customers.stream()
                .map(this::convertToResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    public List<CustomerResponseDTO> getCustomersByStatus(String status) {
        if (status == null || status.isBlank()) {
            return getAllCustomers();
        }

        CustomerStatus customerStatus;
        try {
            customerStatus = CustomerStatus.valueOf(status.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid status value: " + status + ". Allowed: ACTIVE or INACTIVE");
        }

        return customerRepository.findByStatus(customerStatus)
                .stream()
                .map(this::convertToResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
public List<CustomerResponseDTO> advancedSearch(String name, String email, String status) {
    List<Customer> customers = customerRepository.findAll();

    String nameLower = name != null ? name.toLowerCase(Locale.ROOT) : null;
    String emailLower = email != null ? email.toLowerCase(Locale.ROOT) : null;

    CustomerStatus statusFilter = null;
    if (status != null && !status.isBlank()) {
        try {
            statusFilter = CustomerStatus.valueOf(status.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid status value: " + status + ". Allowed: ACTIVE or INACTIVE");
        }
    }

    // biến final dùng trong lambda
    final CustomerStatus finalStatusFilter = statusFilter;

    return customers.stream()
            .filter(c -> nameLower == null ||
                    c.getFullName().toLowerCase(Locale.ROOT).contains(nameLower))
            .filter(c -> emailLower == null ||
                    c.getEmail().toLowerCase(Locale.ROOT).contains(emailLower))
            .filter(c -> finalStatusFilter == null ||
                    c.getStatus() == finalStatusFilter)
            .map(this::convertToResponseDTO)
            .collect(Collectors.toList());
}


    // ----------------- CRUD CƠ BẢN (Part A) -----------------

    @Override
    public CustomerResponseDTO getCustomerById(Long id) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with id: " + id));
        return convertToResponseDTO(customer);
    }

    @Override
    public CustomerResponseDTO createCustomer(CustomerRequestDTO requestDTO) {
        if (customerRepository.existsByCustomerCode(requestDTO.getCustomerCode())) {
            throw new DuplicateResourceException("Customer code already exists: " + requestDTO.getCustomerCode());
        }

        if (customerRepository.existsByEmail(requestDTO.getEmail())) {
            throw new DuplicateResourceException("Email already exists: " + requestDTO.getEmail());
        }

        Customer customer = convertToEntity(requestDTO);
        Customer saved = customerRepository.save(customer);
        return convertToResponseDTO(saved);
    }

    @Override
    public CustomerResponseDTO updateCustomer(Long id, CustomerRequestDTO requestDTO) {
        Customer existing = customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with id: " + id));

        // Check duplicate code nếu đổi code
        if (!existing.getCustomerCode().equals(requestDTO.getCustomerCode()) &&
                customerRepository.existsByCustomerCode(requestDTO.getCustomerCode())) {
            throw new DuplicateResourceException("Customer code already exists: " + requestDTO.getCustomerCode());
        }

        // Check duplicate email nếu đổi email
        if (!existing.getEmail().equals(requestDTO.getEmail()) &&
                customerRepository.existsByEmail(requestDTO.getEmail())) {
            throw new DuplicateResourceException("Email already exists: " + requestDTO.getEmail());
        }

        existing.setCustomerCode(requestDTO.getCustomerCode());
        existing.setFullName(requestDTO.getFullName());
        existing.setEmail(requestDTO.getEmail());
        existing.setPhone(requestDTO.getPhone());
        existing.setAddress(requestDTO.getAddress());

        if (requestDTO.getStatus() != null) {
            existing.setStatus(CustomerStatus.valueOf(requestDTO.getStatus().toUpperCase(Locale.ROOT)));
        }

        Customer saved = customerRepository.save(existing);
        return convertToResponseDTO(saved);
    }

    @Override
    public CustomerResponseDTO partialUpdateCustomer(Long id, CustomerUpdateDTO updateDTO) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with id: " + id));

        // Nếu đổi email, check duplicate
        if (updateDTO.getEmail() != null &&
                !updateDTO.getEmail().equals(customer.getEmail()) &&
                customerRepository.existsByEmail(updateDTO.getEmail())) {
            throw new DuplicateResourceException("Email already exists: " + updateDTO.getEmail());
        }

        if (updateDTO.getFullName() != null) {
            customer.setFullName(updateDTO.getFullName());
        }
        if (updateDTO.getEmail() != null) {
            customer.setEmail(updateDTO.getEmail());
        }
        if (updateDTO.getPhone() != null) {
            customer.setPhone(updateDTO.getPhone());
        }
        if (updateDTO.getAddress() != null) {
            customer.setAddress(updateDTO.getAddress());
        }

        Customer saved = customerRepository.save(customer);
        return convertToResponseDTO(saved);
    }

    @Override
    public void deleteCustomer(Long id) {
        if (!customerRepository.existsById(id)) {
            throw new ResourceNotFoundException("Customer not found with id: " + id);
        }
        customerRepository.deleteById(id);
    }

    // ----------------- HELPER: ENTITY <-> DTO -----------------

    private CustomerResponseDTO convertToResponseDTO(Customer customer) {
        CustomerResponseDTO dto = new CustomerResponseDTO();
        dto.setId(customer.getId());
        dto.setCustomerCode(customer.getCustomerCode());
        dto.setFullName(customer.getFullName());
        dto.setEmail(customer.getEmail());
        dto.setPhone(customer.getPhone());
        dto.setAddress(customer.getAddress());
        dto.setStatus(customer.getStatus() != null ? customer.getStatus().name() : null);
        dto.setCreatedAt(customer.getCreatedAt());
        return dto;
    }

    private Customer convertToEntity(CustomerRequestDTO dto) {
        Customer customer = new Customer();
        customer.setCustomerCode(dto.getCustomerCode());
        customer.setFullName(dto.getFullName());
        customer.setEmail(dto.getEmail());
        customer.setPhone(dto.getPhone());
        customer.setAddress(dto.getAddress());

        if (dto.getStatus() != null) {
            customer.setStatus(CustomerStatus.valueOf(dto.getStatus().toUpperCase(Locale.ROOT)));
        } else {
            customer.setStatus(CustomerStatus.ACTIVE);
        }
        return customer;
    }
}
