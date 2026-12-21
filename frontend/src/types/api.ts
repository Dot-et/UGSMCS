export type Role = "ADMINISTRATOR" | "SECURITY_OFFICER";
export type AccountStatus = "ACTIVE" | "DISABLED";
export type EquipmentType = "DESKTOP_COMPUTER" | "LAPTOP_COMPUTER" | "PROJECTOR";
export type OwnershipType = "UNIVERSITY_OWNED" | "PERSONALLY_OWNED";
export type CurrentStatus = "INSIDE" | "OUTSIDE";
export type LifecycleStatus = "ACTIVE" | "LOST" | "STOLEN" | "TRANSFERRED";
export type ApprovalStatus = "PENDING" | "APPROVED" | "REJECTED";
export type PersonType = "STUDENT" | "STAFF" | "GUEST";
export type TransactionType = "ENTRY" | "EXIT";
export type TransactionStatus = "SUCCESS" | "BLOCKED" | "FAILED";
export type TransactionSource = "GATE" | "OPENING";
export type BlockReason =
  | "RECORD_NOT_FOUND" | "RECORD_INACTIVE" | "NOT_APPROVED"
  | "LIFECYCLE_RESTRICTED" | "IDENTIFIER_MISMATCH" | "OWNER_MISMATCH"
  | "ALREADY_INSIDE" | "ALREADY_OUTSIDE";

export interface LoginRequest { username: string; password: string; }
export interface LoginResponse { username: string; role: Role; mustChangePassword?: boolean; }
export interface ChangePasswordRequest { username: string; currentPassword: string; newPassword: string; }
export interface MeResponse { username: string; role: Role; }

export interface User {
  id: number; username: string; fullName: string; role: Role;
  accountStatus: AccountStatus; mustChangePassword: boolean;
}
export interface CreateUserRequest { username: string; fullName: string; password: string; }
export interface UpdateUserStatusRequest { status: AccountStatus; }
export interface ResetPasswordRequest { newPassword: string; }

export interface AuditLogEntry {
  id: number; username: string; actionType: string; affectedRecord: string;
  recordId: number | string | null; oldValue: string | null; newValue: string | null;
  actionDate: string; description: string | null;
}

export interface Category { id: number; name: string; description: string | null; active: boolean; }
export interface CategoryInput { name: string; description: string | null; active: boolean | null; }
export interface AuthorizationRule {
  categoryId: number; categoryName: string; authorizationRequired: boolean;
}
export interface UpdateAuthorizationRuleRequest { authorizationRequired: boolean; }

export interface ResponsibleEntity { id: number; name: string; description: string | null; active: boolean; }
export interface EntityInput { name: string; description: string | null; }

export interface Person {
  id: number; personType: PersonType; fullName: string;
  identificationNumber: string | null; guestId: string | null;
  identityDocumentType: string | null; identityDocumentNumber: string | null;
  phone: string | null;`n  hasPhoto?: boolean; active: boolean;
}
export interface PersonInput {
  personType: PersonType; fullName: string;
  identificationNumber: string | null; identityDocumentType: string | null;
  identityDocumentNumber: string | null; phone: string | null;
  identityVerified: boolean;
}
export interface PersonUpdateInput { fullName: string; phone: string | null; }

export interface Material {
  id: number; equipmentType: EquipmentType; brand: string; model: string;
  serialNumber: string | null; assetTag: string | null;
  categoryId: number; categoryName: string;
  ownershipType: OwnershipType; personId: number | null; personName: string | null;
  entityId: number | null; entityName: string | null;
  description: string | null; alternativeDescription: string | null;
  quantity: number; availableQuantity: number;
  currentStatus: CurrentStatus; lifecycleStatus: LifecycleStatus;
  approvalStatus: ApprovalStatus; active: boolean;
}
export interface MaterialInput {
  equipmentType: EquipmentType; brand: string; model: string;
  serialNumber: string | null; assetTag: string | null; categoryId: number;
  ownershipType: OwnershipType; personId: number | null; entityId: number | null;
  description: string | null; alternativeDescription: string | null;
  initialStatus: CurrentStatus | null;
}
export interface LifecycleChangeRequest { lifecycleStatus: LifecycleStatus; }
export interface StatusCorrectionRequest { currentStatus: CurrentStatus; reason: string; }

export interface GateRequest {
  materialId: number; personId: number | null; entityId: number | null;
  carrierPersonId: number | null; identityVerified: boolean;
  identifierConfirmed: boolean; authorizationVerified: boolean | null;
  authorizationDocumentNumber: string | null; notes: string | null;
}
export interface GateResult {
  status: TransactionStatus; blockReason: BlockReason | null; message: string;
  transactionId: number | null; currentStatus: CurrentStatus | null;
}

export interface Transaction {
  id: number; materialId: number | null; material: string | null;
  type: TransactionType; status: TransactionStatus; blockReason: BlockReason | null;
  source: TransactionSource; person: string | null; entity: string | null;
  carrier: string | null; performedBy: string; transactionTime: string;
  identifierChecked: boolean; identifierConfirmed: boolean; notes: string | null;
}
export interface Page<T> {
  content: T[]; totalElements: number; totalPages: number; number: number; size: number;
}




