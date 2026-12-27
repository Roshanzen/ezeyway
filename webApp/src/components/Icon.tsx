import React from 'react';

interface IconProps {
  name: string;
  filled?: boolean;
  className?: string;
  ariaHidden?: boolean;
}

export function Icon({ name, filled = false, className = '', ariaHidden = true }: IconProps) {
  return (
    <span
      className={`material-symbols-outlined ${className}`}
      style={
        filled
          ? { fontVariationSettings: "'FILL' 1, 'wght' 500, 'GRAD' 0, 'opsz' 24" }
          : undefined
      }
      aria-hidden={ariaHidden}
    >
      {name}
    </span>
  );
}
