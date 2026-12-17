-- CEO(1) <- Director(2) <- Manager(3) <- Ali(4)  |  Hana HR(5) <- Director(2)
INSERT INTO employee (id, name, email, manager_id, active) VALUES
                                                               (1, 'CEO',      'ceo@poc.test',      NULL, TRUE),
                                                               (2, 'Director', 'director@poc.test', 1,    TRUE),
                                                               (3, 'Manager',  'manager@poc.test',  2,    TRUE),
                                                               (4, 'Ali',      'ali@poc.test',      3,    TRUE),
                                                               (5, 'Hana HR',  'hana@poc.test',     2,    TRUE);
SELECT setval(pg_get_serial_sequence('employee', 'id'), 5);

INSERT INTO request_type (id, code, name, parent_id) VALUES
                                                         (1, 'LEAVE',  'Leave',        NULL),
                                                         (2, 'ANNUAL', 'Annual leave', 1),
                                                         (3, 'UNPAID', 'Unpaid leave', 1),
                                                         (4, 'SICK',   'Sick leave',   1),
                                                         (5, 'EXCUSE', 'Excuse',       NULL);
SELECT setval(pg_get_serial_sequence('request_type', 'id'), 5);

INSERT INTO workflow_def (id, request_type_id) VALUES (1, 1), (2, 2), (3, 3), (4, 5);
SELECT setval(pg_get_serial_sequence('workflow_def', 'id'), 4);

INSERT INTO workflow_step (id, workflow_def_id, step_order, name, approval_mode, min_approvals, conditions) VALUES
                                                                                                                (1, 1, 1, 'Full management chain',   'ALL', NULL, NULL),
                                                                                                                (2, 2, 1, 'Direct manager',          'ALL', NULL, NULL),
                                                                                                                (3, 3, 1, 'Direct manager',          'ALL', NULL, NULL),
                                                                                                                (4, 3, 2, 'Manager of manager (more than 3 days)', 'ALL', NULL,
                                                                                                                 '{"all":[{"field":"days","op":"GT","value":3}]}'),
                                                                                                                (5, 4, 1, 'Manager or HR',           'ANY', NULL, NULL);
SELECT setval(pg_get_serial_sequence('workflow_step', 'id'), 5);

INSERT INTO workflow_step_approver (workflow_step_id, approver_type, manager_level, emp_id) VALUES
                                                                                                (1, 'FULL_CHAIN',        NULL, NULL),
                                                                                                (2, 'MANAGER_LEVEL',     1,    NULL),
                                                                                                (3, 'MANAGER_LEVEL',     1,    NULL),
                                                                                                (4, 'MANAGER_LEVEL',     2,    NULL),
                                                                                                (5, 'MANAGER_LEVEL',     1,    NULL),
                                                                                                (5, 'SPECIFIC_EMPLOYEE', NULL, 5);