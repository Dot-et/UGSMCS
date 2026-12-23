import { forwardRef } from "react";
import type { InputHTMLAttributes } from "react";

interface InputProps extends InputHTMLAttributes<HTMLInputElement> {
  hasError?: boolean;
}

export const Input = forwardRef<HTMLInputElement, InputProps>(
  ({ hasError, className = "", ...rest }, ref) => (
    <input ref={ref} className={`input ${hasError ? "has-error" : ""} ${className}`} {...rest} />
  )
);
Input.displayName = "Input";
