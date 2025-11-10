import { z } from 'zod'

/**
 * 회원가입 유효성 검증 스키마
 */
export const signupSchema = z.object({
  email: z
    .string()
    .email('올바른 이메일 주소를 입력해주세요.')
    .min(1, '이메일을 입력해주세요.'),
  password: z
    .string()
    .min(8, '비밀번호는 8자 이상이어야 합니다.')
    .regex(
      /^(?=.*[a-zA-Z])(?=.*\d)(?=.*[!@#$%^&*])/,
      '비밀번호는 영문, 숫자, 특수문자를 모두 포함해야 합니다.'
    ),
  passwordConfirm: z
    .string()
    .min(1, '비밀번호 재입력을 해주세요.'),
  name: z
    .string()
    .min(1, '닉네임을 입력해주세요.')
    .max(20, '닉네임은 20자 이하여야 합니다.')
    .regex(
      /^[가-힣a-zA-Z0-9\s]+$/,
      '닉네임은 한글, 영문, 숫자만 포함할 수 있습니다.'
    ),
  phone: z
    .string()
    .regex(
      /^01[0-9]-\d{3,4}-\d{4}$/,
      '전화번호 형식은 010-XXXX-XXXX 입니다.'
    ),
  address: z
    .string()
    .optional()
    .or(z.literal('')),
  agreeTerms: z
    .boolean()
    .refine(val => val === true, '약관에 동의해주세요.'),
}).refine(
  (data) => data.password === data.passwordConfirm,
  {
    message: '비밀번호가 일치하지 않습니다.',
    path: ['passwordConfirm'],
  }
)

export type SignupFormData = z.infer<typeof signupSchema>

/**
 * 로그인 유효성 검증 스키마
 */
export const loginSchema = z.object({
  email: z
    .string()
    .email('올바른 이메일 주소를 입력해주세요.')
    .min(1, '이메일을 입력해주세요.'),
  password: z
    .string()
    .min(1, '비밀번호를 입력해주세요.'),
})

export type LoginFormData = z.infer<typeof loginSchema>

/**
 * 회원정보 수정 유효성 검증 스키마
 */
export const memberUpdateSchema = z.object({
  name: z
    .string()
    .min(1, '닉네임을 입력해주세요.')
    .max(20, '닉네임은 20자 이하여야 합니다.')
    .regex(
      /^[가-힣a-zA-Z0-9\s]+$/,
      '닉네임은 한글, 영문, 숫자만 포함할 수 있습니다.'
    ),
  phone: z
    .string()
    .regex(
      /^01[0-9]-\d{3,4}-\d{4}$/,
      '전화번호 형식은 010-XXXX-XXXX 입니다.'
    ),
  address: z
    .string()
    .optional()
    .or(z.literal('')),
})

export type MemberUpdateFormData = z.infer<typeof memberUpdateSchema>
