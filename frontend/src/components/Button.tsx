import { forwardRef } from "react";
import type { ButtonHTMLAttributes, ReactNode } from "react";

type Variant = "primary" | "secondary" | "danger" | "ghost";
type Size = "sm" | "md" | "lg";

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: Variant;
  size?: Size;
  loading?: boolean;
  block?: boolean;
  icon?: ReactNode;
}

export const Button = forwardRef<HTMLButtonElement, ButtonProps>(
  ({ variant = "secondary", size = "md", loading, block, icon, children, disabled, className = "", ...rest }, ref) => {
    const variantClass = variant === "secondary" ? "" : `btn-${variant}`;
    const sizeClass = size === "md" ? "" : `btn-${size}`;
    const classes = [
      "btn",
      variantClass,
      sizeClass,
      block ? "btn-block" : "",
      className,
    ].filter(Boolean).join(" ");

    return (
      <button ref={ref} className={classes} disabled={disabled || loading} {...rest}>
        {loading ? <span className="spinner" style={{ width: 14, height: 14 }}></span> : icon}
        {children}
      </button>
    );
  }
);
Button.displayName = "Button";
